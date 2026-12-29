package com.mcremix.client.uv;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import javax.annotation.Nullable;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import com.mcremix.ores.HiddenOreBlock;
import com.mcremix.registry.ModTags;
import com.mcremix.uv.UvLight;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.createmod.catnip.render.SuperRenderTypeBuffer;
import net.createmod.ponder.api.level.PonderLevel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.model.data.ModelData;
import net.minecraftforge.client.model.data.ModelDataManager;

/**
 * What one UV Lamp shines on, and drawing it (0.158.0). {@link #scan} finds the faces of blocks its light reaches: in the
 * beam, turned toward the lamp and with nothing solid between. {@link #draw} lays the light over them, each face drawn
 * again from its own model and added to what is there: the rock's texture in the lamp's faint violet, and at full
 * brightness, whatever the light round about, the pixels of it that glow ({@link UvGlow}).
 * <p>
 * A scan is done once a tick at most, and the light on each corner worked out each frame from where the lamp is and points
 * by then, so a beam sweeps smoothly. A glow that outlasts the light, as Franklin's willemite's does, fades over a second
 * or two once the beam has moved on.
 * <p>
 * Small lights that shine all round them, a grove of mushrooms say, are lit the same way but together ({@link #scanRound}):
 * each corner by whichever of them lights it best, worked out as it is found, since they stay where they are.
 */
final class UvBeam {
	/** Mercury vapour's own light, what of it can be seen: violet. */
	private static final float RED = 0.46f, GREEN = 0.30f, BLUE = 1f;
	/** How bright that is where it is brightest, and how much of that is lost on a face that glows all over. */
	private static final float VIOLET = 1.3f, DROWNED = 0.85f;
	/** How much of a glow that outlasts the light is left each tick, and how little of it is none. */
	private static final float LEFT_EACH_TICK = 0.93f, GONE = 0.02f;
	/** How far off a face, and in from its corners, the light is tried for: a corner in a corner of a room is still lit. */
	private static final double LIFT = 0.06, INSET = 0.12;
	/** How far past the beam's edge faces are looked for, in degrees, so that turning finds them ready. */
	private static final double MARGIN = 12;
	/** Scans a block's faces are kept for before its model is asked again. */
	private static final int REBUILD = 20;
	/** A model of more faces than this (a machine's) is lit a side at a time rather than a corner at a time. */
	private static final int MANY = 24;

	private final Long2ObjectMap<Lit> lit = new Long2ObjectOpenHashMap<>();
	private final BlockPos.MutableBlockPos next = new BlockPos.MutableBlockPos();
	private final RandomSource random = RandomSource.create();
	private int scans;

	/** A block the light may reach, and its faces that show. */
	private static final class Lit {
		final BlockPos pos;
		final BlockState state;
		final int open;
		final int built;
		final List<Face> faces = new ArrayList<>(6);
		int scan;

		Lit(BlockPos pos, BlockState state, int open, int built) {
			this.pos = pos;
			this.state = state;
			this.open = open;
			this.built = built;
		}
	}

	/**
	 * One face of a block's model: its corners about the block, and where they fall in its texture, in the picture of its
	 * glow and in that of what of the glow lingers.
	 */
	private static final class Face {
		final float[] x = new float[4], y = new float[4], z = new float[4], u = new float[4], v = new float[4];
		@Nullable
		float[] glowU, glowV, lingersU, lingersV;
		float nx, ny, nz;
		@Nullable
		Direction side;
		int tint = 0xFFFFFF;
		/** Whether it is most of a block across, and whether its model has it shine by itself. */
		boolean big, shines;
		/** How much of the lamp's violet shows on it: little on what glows all over, which drowns it. */
		float violet = VIOLET;
		/** Whether the light gets to each corner, as of the last scan and the one before. */
		final float[] seen = new float[4], was = new float[4];
		/** For round lights, whose {@code seen} is how strongly each corner glows: the violet on each, and as of the scan before. */
		final float[] wash = new float[4], washed = new float[4];
		/** How much of the light round about lets it show, and the glow it keeps after the lamp has gone. */
		float shows = 1, kept, keptBefore;
	}

	boolean isEmpty() {
		return lit.isEmpty();
	}

	void clear() {
		lit.clear();
	}

	// ------------------------------------------------------------------------------------------------ finding faces

	/**
	 * Finds what a lamp at {@code from} shining along {@code dir} lights.
	 *
	 * @param atTheEye whether it is looked at from where the lamp is: whatever shows is then lit, so a face is lit all over
	 *                 or not at all, with no shadow's edge across it
	 */
	void scan(Level level, Vec3 from, Vec3 dir, boolean atTheEye) {
		scans++;
		double reach = UvLight.REACH, spread = Math.toRadians(UvLight.OUTER + (atTheEye ? MARGIN : 0));
		double tan = Math.tan(spread), slack = 0.9 / Math.cos(spread);
		int x0 = low(from.x, dir.x, reach, spread), x1 = high(from.x, dir.x, reach, spread);
		int y0 = Math.max(low(from.y, dir.y, reach, spread), level.getMinBuildHeight());
		int y1 = Math.min(high(from.y, dir.y, reach, spread), level.getMaxBuildHeight() - 1);
		int z0 = low(from.z, dir.z, reach, spread), z1 = high(from.z, dir.z, reach, spread);
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		for (int y = y0; y <= y1; y++)
			for (int z = z0; z <= z1; z++)
				for (int x = x0; x <= x1; x++) {
					double dx = x + 0.5 - from.x, dy = y + 0.5 - from.y, dz = z + 0.5 - from.z;
					double far = dx * dx + dy * dy + dz * dz;
					if (far > (reach + 1) * (reach + 1))
						continue;
					double along = dx * dir.x + dy * dir.y + dz * dir.z;
					double wide = Math.max(0, along) * tan + slack;
					if (along < -0.9 || far - along * along > wide * wide)
						continue;
					BlockState state = level.getBlockState(pos.set(x, y, z));
					if (state.isAir() || state.getRenderShape() != RenderShape.MODEL)
						continue;
					// past where the violet shows, only what glows
					if (far > (UvLight.VIOLET_REACH + 1) * (UvLight.VIOLET_REACH + 1) && !UvGlow.glows(state))
						continue;
					int open = open(level, pos, state);
					if (open == 0 && state.isSolidRender(level, pos))
						continue;
					long key = pos.asLong();
					Lit block = lit.get(key);
					if (block == null || block.state != state || block.open != open || scans - block.built >= REBUILD)
						lit.put(key, block = build(level, pos.immutable(), state, open, block));
					block.scan = scans;
					look(level, block, from, dir, atTheEye);
				}
		lit.values().removeIf(block -> block.scan != scans && !linger(level, block));
	}

	/** How many of the lights nearest a face are tried for it. */
	private static final int TRIED = 4;
	/** How bright a round light's violet is on the rock beside it, next to a lamp's. */
	private static final float ROUND_VIOLET = 0.55f;
	/** How strongly what gives off ultraviolet glows in its own, which reaches its skin from inside. */
	private static final float OWN_LIGHT = 0.8f;

	/** Steps of a look round between two glances at the clock, of those that find nothing to light. */
	private static final int GLANCE = 255;

	/** A look round small lights ({@link #round}), and how far it has got. */
	static final class Round {
		private final List<Vec3> lights;
		private final int own;
		private final double reach;
		private final float power;
		private final LongOpenHashSet met = new LongOpenHashSet();
		private int light, at;

		private Round(List<Vec3> lights, int own, double reach, float power) {
			this.lights = lights;
			this.own = own;
			this.reach = reach;
			this.power = power;
		}
	}

	/**
	 * Finds what small lights that shine all round them light between them. Each face takes the light of the one that lights
	 * it best, so that where a dozen stand together it is no brighter than by one, and is lit all over or not at all.
	 *
	 * @param own how many of the lights, from the first, are this scan's: it lights only the blocks nearest one of those, and
	 *            the rest are its neighbours', which light their own, so that no block is lit twice over
	 */
	void scanRound(Level level, List<Vec3> lights, int own, double reach, float power) {
		goOn(level, round(lights, own, reach, power), Long.MAX_VALUE);
	}

	/** Starts a {@link #scanRound} that is done a little at a time ({@link #goOn}). */
	Round round(List<Vec3> lights, int own, double reach, float power) {
		scans++;
		return new Round(lights, own, reach, power);
	}

	/**
	 * Goes on with a look round until it is done, or until the clock ({@link System#nanoTime}) says {@code until}, Long.MAX_VALUE
	 * for never. Whether it is done; before that what was found the last time still stands beside what is new.
	 */
	boolean goOn(Level level, Round round, long until) {
		int[] ball = ball(round.reach);
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		int steps = 0;
		for (; round.light < round.own; round.light++, round.at = 0) {
			BlockPos at = BlockPos.containing(round.lights.get(round.light));
			while (round.at < ball.length) {
				int step = ball[round.at++];
				pos.setWithOffset(at, (step >> 16) - 64, (step >> 8 & 255) - 64, (step & 255) - 64);
				boolean lights = round.met.add(pos.asLong()) && shineRound(level, pos, round);
				if ((lights || (++steps & GLANCE) == 0) && until != Long.MAX_VALUE && System.nanoTime() - until >= 0)
					return false;
			}
		}
		lit.values().removeIf(block -> block.scan != scans && !linger(level, block));
		return true;
	}

	private static int[] ball = {};
	private static double ballReach = -1;

	/** The steps from a block to all those a light in it may reach, x, y and z in a byte each, 64 more than they are. */
	private static int[] ball(double reach) {
		if (reach != ballReach) {
			int around = Mth.ceil(reach);
			IntArrayList steps = new IntArrayList();
			for (int y = -around; y <= around; y++)
				for (int z = -around; z <= around; z++)
					for (int x = -around; x <= around; x++)
						if (x * x + y * y + z * z <= (reach + 0.9) * (reach + 0.9))
							steps.add(x + 64 << 16 | y + 64 << 8 | z + 64);
			ball = steps.toIntArray();
			ballReach = reach;
		}
		return ball;
	}

	/** Finds how the lights of a look round light one block. Whether it is one that they do. */
	private boolean shineRound(Level level, BlockPos.MutableBlockPos pos, Round round) {
		BlockState state = level.getBlockState(pos);
		if (state.isAir() || state.getRenderShape() != RenderShape.MODEL)
			return false;
		int open = open(level, pos, state);
		if (open == 0 && state.isSolidRender(level, pos)
			|| round.own < round.lights.size() && !nearest(round.lights, round.own, pos))
			return false;
		long key = pos.asLong();
		Lit block = lit.get(key);
		if (block == null || block.state != state || block.open != open || scans - block.built >= REBUILD)
			lit.put(key, block = build(level, pos.immutable(), state, open, block));
		block.scan = scans;
		float inside = state.is(ModTags.Blocks.GIVES_ULTRAVIOLET) ? round.power * OWN_LIGHT : 0;
		for (Face face : block.faces)
			shineRound(level, block, face, round.lights, round.reach, round.power, inside);
		return true;
	}

	/** Whether the light nearest a block is one of the first few. */
	private static boolean nearest(List<Vec3> lights, int own, BlockPos pos) {
		double x = pos.getX() + 0.5, y = pos.getY() + 0.5, z = pos.getZ() + 0.5, least = Double.MAX_VALUE;
		int best = 0;
		for (int i = 0; i < lights.size(); i++) {
			Vec3 light = lights.get(i);
			double far = light.distanceToSqr(x, y, z);
			// of two as near, the same one whichever scan asks
			if (far < least || far == least && first(light, lights.get(best))) {
				least = far;
				best = i;
			}
		}
		return best < own;
	}

	private static boolean first(Vec3 a, Vec3 b) {
		return a.x != b.x ? a.x < b.x : a.z != b.z ? a.z < b.z : a.y < b.y;
	}

	private void shineRound(Level level, Lit block, Face face, List<Vec3> lights, double reach, float power, float inside) {
		System.arraycopy(face.seen, 0, face.was, 0, 4);
		System.arraycopy(face.wash, 0, face.washed, 0, 4);
		Arrays.fill(face.seen, inside);
		Arrays.fill(face.wash, 0);
		double mx = (face.x[0] + face.x[1] + face.x[2] + face.x[3]) / 4, my = (face.y[0] + face.y[1] + face.y[2] + face.y[3]) / 4,
			mz = (face.z[0] + face.z[1] + face.z[2] + face.z[3]) / 4;
		double x = block.pos.getX() + mx, y = block.pos.getY() + my, z = block.pos.getZ() + mz;
		// the nearest few of the lights it faces, nearest first
		Vec3[] near = new Vec3[TRIED];
		double[] off = new double[TRIED];
		Arrays.fill(off, reach * reach);
		for (Vec3 light : lights) {
			double far = light.distanceToSqr(x, y, z);
			if (far >= off[TRIED - 1] || face.nx * (light.x - x) + face.ny * (light.y - y) + face.nz * (light.z - z) <= 0)
				continue;
			int at = TRIED - 1;
			for (; at > 0 && off[at - 1] > far; at--) {
				off[at] = off[at - 1];
				near[at] = near[at - 1];
			}
			off[at] = far;
			near[at] = light;
		}
		for (Vec3 light : near) {
			if (light == null || !reaches(level, block.pos, face, mx, my, mz, mx, my, mz, light))
				continue;
			for (int i = 0; i < 4; i++) {
				double dx = light.x - block.pos.getX() - face.x[i], dy = light.y - block.pos.getY() - face.y[i], dz = light.z - block.pos.getZ() - face.z[i];
				double far = Math.max(0.05, Math.sqrt(dx * dx + dy * dy + dz * dz));
				float square = (float) Math.max(0, (face.nx * dx + face.ny * dy + face.nz * dz) / far);
				face.seen[i] = Math.max(face.seen[i], power * UvLight.round(far, reach) * Math.min(1, 0.6f + 0.6f * square));
				face.wash[i] = Math.max(face.wash[i], power * ROUND_VIOLET * UvLight.violet(far * UvLight.VIOLET_REACH / reach) * (0.25f + 0.75f * square));
			}
		}
		float bright = block.state.isSolidRender(level, block.pos) ? 0 : brightness(level, block.pos);
		if (face.side != null)
			bright = Math.max(bright, brightness(level, next.setWithOffset(block.pos, face.side)));
		face.shows = UvLight.shows(bright);
		keep(face, (face.seen[0] + face.seen[1] + face.seen[2] + face.seen[3]) / 4);
	}

	/** Finds every face of a Ponder scene's blocks that shows, for {@link #darken}. */
	void scanAll(Level level, BoundingBox scene) {
		scans++;
		lit.clear();
		for (BlockPos pos : BlockPos.betweenClosed(scene.minX(), scene.minY(), scene.minZ(), scene.maxX(), scene.maxY(),
			scene.maxZ())) {
			BlockState state = level.getBlockState(pos);
			if (state.getRenderShape() == RenderShape.MODEL)
				lit.put(pos.asLong(), build(level, pos.immutable(), state, open(level, pos, state), null));
		}
	}

	/** The lamp is out: what still glows goes on fading. */
	void fade(Level level) {
		scans++;
		lit.values().removeIf(block -> !linger(level, block));
	}

	/** Takes the last scan as it stands, with nothing left to ease into: for a lamp that does not move. */
	void settle() {
		for (Lit block : lit.values())
			for (Face face : block.faces) {
				System.arraycopy(face.seen, 0, face.was, 0, 4);
				System.arraycopy(face.wash, 0, face.washed, 0, 4);
				face.keptBefore = face.kept;
			}
	}

	/** Whether every block it lights is still as it was when last looked at. */
	boolean stillThere(Level level) {
		for (Lit block : lit.values())
			if (level.getBlockState(block.pos) != block.state)
				return false;
		return true;
	}

	private static int low(double from, double dir, double reach, double spread) {
		return Mth.floor(from - extent(-dir, reach, spread) - 0.5);
	}

	private static int high(double from, double dir, double reach, double spread) {
		return Mth.floor(from + extent(dir, reach, spread) + 0.5);
	}

	/** How far a cone reaches along an axis its own axis is at this cosine to. */
	private static double extent(double cos, double reach, double spread) {
		double angle = Math.max(0, Math.acos(Mth.clamp(cos, -1, 1)) - spread);
		return angle >= Math.PI / 2 ? 0 : reach * Math.cos(angle);
	}

	/** The sides of a block that show, a bit for each. */
	private int open(Level level, BlockPos pos, BlockState state) {
		int open = 0;
		for (Direction side : Direction.values()) {
			next.setWithOffset(pos, side);
			if (level.getBlockState(next).isSolidRender(level, next) || !Block.shouldRenderFace(state, level, pos, side, next))
				continue;
			open |= 1 << side.ordinal();
		}
		return open;
	}

	/** A block's faces that show, from its own model as it is drawn where it is, keeping what the light did to the last. */
	private Lit build(Level level, BlockPos pos, BlockState state, int open, @Nullable Lit last) {
		// not all of a wall asked again in the same tick
		Lit block = new Lit(pos, state, open, last == null ? scans - (pos.hashCode() & 7) : scans);
		BakedModel model = Minecraft.getInstance().getBlockRenderer().getBlockModel(state);
		ModelDataManager manager = level.getModelDataManager();
		ModelData known = manager == null ? null : manager.getAt(pos);
		ModelData data = model.getModelData(level, pos, state, known == null ? ModelData.EMPTY : known);
		long seed = state.getSeed(pos);
		Vec3 offset = state.getOffset(level, pos);
		for (int s = 0; s <= 6; s++) {
			Direction side = s == 6 ? null : Direction.from3DDataValue(s);
			if (side != null && (open >> s & 1) == 0)
				continue;
			random.setSeed(seed);
			for (BakedQuad quad : model.getQuads(state, side, random, data, null)) {
				Face face = face(level, pos, state, quad, seed, offset);
				if (face != null)
					block.faces.add(face);
			}
		}
		// the same faces as before, most often: they stay as lit as they were
		if (last != null && last.state == state && last.faces.size() == block.faces.size())
			for (int i = 0; i < block.faces.size(); i++) {
				Face old = last.faces.get(i), face = block.faces.get(i);
				System.arraycopy(old.seen, 0, face.seen, 0, 4);
				System.arraycopy(old.was, 0, face.was, 0, 4);
				System.arraycopy(old.wash, 0, face.wash, 0, 4);
				System.arraycopy(old.washed, 0, face.washed, 0, 4);
				face.kept = old.kept;
				face.keptBefore = old.keptBefore;
			}
		return block;
	}

	@Nullable
	private static Face face(Level level, BlockPos pos, BlockState state, BakedQuad quad, long seed, Vec3 offset) {
		int[] data = quad.getVertices();
		if (data.length < 32)
			return null;
		Face face = new Face();
		for (int i = 0; i < 4; i++) {
			int at = i * (data.length / 4);
			face.x[i] = Float.intBitsToFloat(data[at]) + (float) offset.x;
			face.y[i] = Float.intBitsToFloat(data[at + 1]) + (float) offset.y;
			face.z[i] = Float.intBitsToFloat(data[at + 2]) + (float) offset.z;
			face.u[i] = Float.intBitsToFloat(data[at + 4]);
			face.v[i] = Float.intBitsToFloat(data[at + 5]);
		}
		// which way it faces, by its corners, as a model may be turned any way
		float ax = face.x[2] - face.x[0], ay = face.y[2] - face.y[0], az = face.z[2] - face.z[0];
		float bx = face.x[3] - face.x[1], by = face.y[3] - face.y[1], bz = face.z[3] - face.z[1];
		float nx = ay * bz - az * by, ny = az * bx - ax * bz, nz = ax * by - ay * bx;
		float length = Mth.sqrt(nx * nx + ny * ny + nz * nz);
		if (length < 1e-6f)
			return null;
		face.nx = nx / length;
		face.ny = ny / length;
		face.nz = nz / length;
		face.big = length > 0.5f;
		face.side = quad.getDirection();
		face.shines = data[6] != 0;
		UvGlow.Glow glow = state.getBlock() instanceof HiddenOreBlock ore ? UvGlow.hidden(ore, seed, face.side)
			: UvGlow.of(quad);
		if (glow != null) {
			TextureAtlasSprite plain = glow.plain() == null ? quad.getSprite() : glow.plain();
			face.glowU = across(plain, glow.picture(), face.u);
			face.glowV = down(plain, glow.picture(), face.v);
			if (glow.lingers() != null) {
				face.lingersU = across(plain, glow.lingers(), face.u);
				face.lingersV = down(plain, glow.lingers(), face.v);
			}
			face.violet = VIOLET * (1 - DROWNED * glow.covers());
		}
		if (quad.isTinted()) {
			int tint = Minecraft.getInstance().getBlockColors().getColor(state, level, pos, quad.getTintIndex());
			face.tint = tint == -1 ? 0xFFFFFF : tint;
		}
		return face;
	}

	private static float[] across(TextureAtlasSprite from, TextureAtlasSprite to, float[] u) {
		float[] moved = new float[4];
		for (int i = 0; i < 4; i++)
			moved[i] = UvGlow.u(from, to, u[i]);
		return moved;
	}

	private static float[] down(TextureAtlasSprite from, TextureAtlasSprite to, float[] v) {
		float[] moved = new float[4];
		for (int i = 0; i < 4; i++)
			moved[i] = UvGlow.v(from, to, v[i]);
		return moved;
	}

	/** Finds which corners of a block's faces the light gets to, and how bright it already is there. */
	private void look(Level level, Lit block, Vec3 from, Vec3 dir, boolean atTheEye) {
		int sides = 0, sidesSeen = 0;
		boolean many = block.faces.size() > MANY, solid = block.state.isSolidRender(level, block.pos);
		double px = block.pos.getX() - from.x, py = block.pos.getY() - from.y, pz = block.pos.getZ() - from.z;
		for (Face face : block.faces) {
			System.arraycopy(face.seen, 0, face.was, 0, 4);
			double mx = 0, my = 0, mz = 0;
			for (int i = 0; i < 4; i++) {
				mx += face.x[i] / 4;
				my += face.y[i] / 4;
				mz += face.z[i] / 4;
			}
			double toward = -(face.nx * (px + mx) + face.ny * (py + my) + face.nz * (pz + mz));
			if (toward <= 0) {
				for (int i = 0; i < 4; i++)
					face.seen[i] = 0;
				keep(face, 0);
				continue;
			}
			if (many) {
				int bit = 1 << (face.side == null ? 6 : face.side.ordinal());
				if ((sides & bit) == 0) {
					sides |= bit;
					if (reaches(level, block.pos, face, mx, my, mz, mx, my, mz, from))
						sidesSeen |= bit;
				}
				for (int i = 0; i < 4; i++)
					face.seen[i] = (sidesSeen & bit) != 0 ? 1 : 0;
			} else if (atTheEye) {
				boolean any = reaches(level, block.pos, face, mx, my, mz, mx, my, mz, from);
				for (int i = 0; i < 4 && !any; i++)
					any = reaches(level, block.pos, face, face.x[i], face.y[i], face.z[i], mx, my, mz, from);
				for (int i = 0; i < 4; i++)
					face.seen[i] = any ? 1 : 0;
			} else
				for (int i = 0; i < 4; i++)
					face.seen[i] = reaches(level, block.pos, face, face.x[i], face.y[i], face.z[i], mx, my, mz, from) ? 1
						: 0;
			// the light falling on it is the light in front of it, or in its own space where it does not fill that
			float bright = solid ? 0 : brightness(level, block.pos);
			if (face.side != null)
				bright = Math.max(bright, brightness(level, next.setWithOffset(block.pos, face.side)));
			face.shows = UvLight.shows(bright);
			if (face.lingersU != null) {
				double dx = px + mx, dy = py + my, dz = pz + mz, far = Math.sqrt(dx * dx + dy * dy + dz * dz);
				float shine = UvLight.cone((dx * dir.x + dy * dir.y + dz * dir.z) / far) * UvLight.glow(far);
				keep(face, shine * (face.seen[0] + face.seen[1] + face.seen[2] + face.seen[3]) / 4);
			}
		}
	}

	private static boolean reaches(Level level, BlockPos pos, Face face, double x, double y, double z, double mx,
		double my, double mz, Vec3 from) {
		return UvLight.clear(level, from, new Vec3(pos.getX() + x + (mx - x) * INSET + face.nx * LIFT,
			pos.getY() + y + (my - y) * INSET + face.ny * LIFT, pos.getZ() + z + (mz - z) * INSET + face.nz * LIFT), pos);
	}

	/** How bright it is at a block, by lamps or by the sky as it is now, 0 to 1, as the game draws it. */
	static float brightness(Level level, BlockPos pos) {
		// Ponder's scenes are lit all over, whatever they are of: a lamp's is shown as in the dark
		if (level instanceof PonderLevel)
			return 0;
		float lamps = LightTexture.getBrightness(level.dimensionType(), level.getBrightness(LightLayer.BLOCK, pos));
		float day = level instanceof ClientLevel client ? client.getSkyDarken(1) * 0.95f + 0.05f : 1;
		float sky = LightTexture.getBrightness(level.dimensionType(), level.getBrightness(LightLayer.SKY, pos)) * day;
		return Math.max(lamps, sky);
	}

	/** What a glow that outlasts the light has left: as much as the light gives it now, or a little less than before. */
	private static void keep(Face face, float shine) {
		face.keptBefore = face.kept;
		if (face.lingersU == null)
			return;
		face.kept = Math.max(shine, face.kept * LEFT_EACH_TICK);
		if (face.kept < GONE)
			face.kept = 0;
	}

	/** Lets a block the light has left fade. Whether it still glows. */
	private static boolean linger(Level level, Lit block) {
		boolean glows = false;
		for (Face face : block.faces) {
			for (int i = 0; i < 4; i++)
				face.was[i] = face.seen[i] = face.wash[i] = face.washed[i] = 0;
			keep(face, 0);
			glows |= face.kept > 0 || face.keptBefore > 0;
		}
		return glows && level.getBlockState(block.pos) == block.state;
	}

	// ------------------------------------------------------------------------------------------------ drawing it

	/**
	 * Lays the light of a lamp now at {@code from}, shining along {@code dir}, over what the last scan found.
	 *
	 * @param type   {@link UvRenderTypes#LIGHT}, or {@link UvRenderTypes#DARK} in a scene that {@link #darken} has made
	 *               dark, to go into the same buffer after it
	 * @param origin where in the world the pose has its origin
	 * @param power  how strongly the lamp burns, 0 to 1
	 */
	void draw(PoseStack ms, MultiBufferSource buffers, RenderType type, Vec3 origin, Vec3 from, Vec3 dir, float power,
		float partialTick) {
		if (lit.isEmpty())
			return;
		VertexConsumer out = last(buffers, type);
		Matrix4f pose = ms.last().pose();
		for (Lit block : lit.values()) {
			// where the block is from the pose's origin, and from the lamp
			float ox = (float) (block.pos.getX() - origin.x), oy = (float) (block.pos.getY() - origin.y),
				oz = (float) (block.pos.getZ() - origin.z);
			float lx = (float) (block.pos.getX() - from.x), ly = (float) (block.pos.getY() - from.y),
				lz = (float) (block.pos.getZ() - from.z);
			for (Face face : block.faces) {
				float kept = Mth.lerp(partialTick, face.keptBefore, face.kept) * face.shows;
				boolean facing = face.nx * (lx + face.x[0]) + face.ny * (ly + face.y[0]) + face.nz * (lz + face.z[0]) < 0;
				if (!facing && kept <= 0)
					continue;
				draw(out, pose, face, ox, oy, oz, lx, ly, lz, dir, facing ? power : 0, kept, partialTick);
			}
		}
	}

	/**
	 * Lays the light {@link #scanRound} found over the blocks, {@code much} of it, part of the way from what the scan before
	 * it found.
	 *
	 * @param eye where it is looked at from, which is the pose's origin
	 */
	void drawRound(PoseStack ms, MultiBufferSource buffers, RenderType type, Vec3 eye, float much, float partialTick) {
		if (lit.isEmpty())
			return;
		VertexConsumer out = last(buffers, type);
		Matrix4f pose = ms.last().pose();
		for (Lit block : lit.values()) {
			float ox = (float) (block.pos.getX() - eye.x), oy = (float) (block.pos.getY() - eye.y),
				oz = (float) (block.pos.getZ() - eye.z);
			for (Face face : block.faces) {
				// turned away from the eye, it would be worked out only to be left out
				if (face.nx * (ox + face.x[0]) + face.ny * (oy + face.y[0]) + face.nz * (oz + face.z[0]) >= 0)
					continue;
				layRound(out, pose, face, ox, oy, oz, much, partialTick, 0.004f);
			}
		}
	}

	/**
	 * Writes the light {@link #scanRound} found, all of it, whichever way its faces are turned, about a corner that stays where
	 * it is: to be kept and drawn from as often as wanted, where {@link #drawRound} works everything out again for each frame.
	 */
	void write(VertexConsumer out, BlockPos corner) {
		Matrix4f pose = new Matrix4f();
		for (Lit block : lit.values())
			for (Face face : block.faces)
				layRound(out, pose, face, block.pos.getX() - corner.getX(), block.pos.getY() - corner.getY(),
					block.pos.getZ() - corner.getZ(), 1, 1, FAINTEST);
	}

	/** The faintest light on a face that is worth keeping: less than this on dark rock is not one step of a screen's colours. */
	private static final float FAINTEST = 0.02f;

	private void layRound(VertexConsumer out, Matrix4f pose, Face face, float ox, float oy, float oz, float much,
		float partialTick, float faintest) {
		float shows = face.shows * much, kept = Mth.lerp(partialTick, face.keptBefore, face.kept) * shows, most = 0, mostGlow = 0, mostAfter = 0;
		for (int j = 0; j <= 1; j++)
			for (int i = 0; i <= 1; i++) {
				int at = j * 2 + i;
				violet[at] = Mth.lerp(partialTick, at(face.washed, i, j), at(face.wash, i, j)) * shows * face.violet;
				glow[at] = Mth.lerp(partialTick, at(face.was, i, j), at(face.seen, i, j)) * shows;
				after[at] = Math.max(0, kept - glow[at]);
				most = Math.max(most, violet[at]);
				mostGlow = Math.max(mostGlow, glow[at]);
				mostAfter = Math.max(mostAfter, after[at]);
			}
		if (most > faintest)
			pieces(out, pose, face, face.u, face.v, violet, 1, ox, oy, oz, RED * (face.tint >> 16 & 255) / 255,
				GREEN * (face.tint >> 8 & 255) / 255, BLUE * (face.tint & 255) / 255);
		if (mostGlow > faintest && face.glowU != null)
			pieces(out, pose, face, face.glowU, face.glowV, glow, 1, ox, oy, oz, 1, 1, 1);
		if (mostAfter > faintest && face.lingersU != null)
			pieces(out, pose, face, face.lingersU, face.lingersV, after, 1, ox, oy, oz, 1, 1, 1);
	}

	/** Lays the dark over what {@link #scanAll} found, but for the faces that shine by themselves. */
	void darken(PoseStack ms, MultiBufferSource buffers, Vec3 origin, float dark) {
		VertexConsumer out = last(buffers, UvRenderTypes.DARK);
		Matrix4f pose = ms.last().pose();
		Arrays.fill(violet, 0, 4, dark);
		for (Lit block : lit.values())
			for (Face face : block.faces)
				if (!face.shines)
					pieces(out, pose, face, face.u, face.v, violet, 1, (float) (block.pos.getX() - origin.x),
						(float) (block.pos.getY() - origin.y), (float) (block.pos.getZ() - origin.z), 0, 0, 0);
	}

	/** Where to draw over the blocks: Ponder draws those after its block entities, but for what asks to go last. */
	private static VertexConsumer last(MultiBufferSource buffers, RenderType type) {
		return buffers instanceof SuperRenderTypeBuffer ponder ? ponder.getLateBuffer(type) : buffers.getBuffer(type);
	}

	/** Scratch for a face's grid of points: how strongly the violet, the glow and what of it lingers show at each. */
	private final float[] violet = new float[25], glow = new float[25], after = new float[25];
	/** Scratch for where one of them is. */
	private final Vector3f corner = new Vector3f();

	private void draw(VertexConsumer out, Matrix4f pose, Face face, float ox, float oy, float oz, float lx, float ly,
		float lz, Vec3 dir, float power, float kept, float partialTick) {
		float near = Float.MAX_VALUE;
		for (int i = 0; i < 4; i++) {
			float dx = lx + face.x[i], dy = ly + face.y[i], dz = lz + face.z[i];
			near = Math.min(near, dx * dx + dy * dy + dz * dz);
		}
		// a big face close by is drawn in pieces, so the beam's round edge is round on it
		int n = !face.big ? 1 : near < 9 ? 4 : near < 64 ? 2 : 1;
		float most = 0, mostGlow = 0, mostAfter = 0;
		for (int j = 0; j <= n; j++)
			for (int i = 0; i <= n; i++) {
				float s = i / (float) n, t = j / (float) n;
				float dx = lx + at(face.x, s, t), dy = ly + at(face.y, s, t), dz = lz + at(face.z, s, t);
				float seen = Mth.lerp(partialTick, at(face.was, s, t), at(face.seen, s, t));
				float far = Mth.sqrt(dx * dx + dy * dy + dz * dz);
				float strength = 0, shine = 0;
				if (power > 0 && seen > 0 && far < UvLight.REACH) {
					far = Math.max(far, 0.05f);
					float cone = UvLight.cone((dx * dir.x + dy * dir.y + dz * dir.z) / far) * seen * power * face.shows;
					// how squarely the light meets it
					float square = -(face.nx * dx + face.ny * dy + face.nz * dz) / far;
					strength = cone * UvLight.violet(far) * (0.25f + 0.75f * square) * face.violet;
					shine = cone * UvLight.glow(far) * Math.min(1, 0.6f + 0.6f * square);
				}
				violet[j * (n + 1) + i] = strength;
				glow[j * (n + 1) + i] = shine;
				// as much more as makes up what the light has left behind
				float left = Math.max(0, kept - shine);
				after[j * (n + 1) + i] = left;
				most = Math.max(most, strength);
				mostGlow = Math.max(mostGlow, shine);
				mostAfter = Math.max(mostAfter, left);
			}
		if (most > 0.004f)
			pieces(out, pose, face, face.u, face.v, violet, n, ox, oy, oz, RED * (face.tint >> 16 & 255) / 255,
				GREEN * (face.tint >> 8 & 255) / 255, BLUE * (face.tint & 255) / 255);
		if (mostGlow > 0.004f && face.glowU != null)
			pieces(out, pose, face, face.glowU, face.glowV, glow, n, ox, oy, oz, 1, 1, 1);
		if (mostAfter > 0.004f && face.lingersU != null)
			pieces(out, pose, face, face.lingersU, face.lingersV, after, n, ox, oy, oz, 1, 1, 1);
	}

	private void pieces(VertexConsumer out, Matrix4f pose, Face face, float[] u, float[] v, float[] strength, int n,
		float ox, float oy, float oz, float r, float g, float b) {
		for (int j = 0; j < n; j++)
			for (int i = 0; i < n; i++)
				for (int c = 0; c < 4; c++) {
					// round the piece the way the face's own corners go: 0, 1, 2, 3 at (0,0), (0,1), (1,1), (1,0)
					int pi = i + (c >> 1), pj = j + ((c + 1) >> 1 & 1);
					float s = pi / (float) n, t = pj / (float) n;
					pose.transformPosition(ox + at(face.x, s, t), oy + at(face.y, s, t), oz + at(face.z, s, t), corner);
					// all in one call, which the game writes several times as fast as a part at a time
					out.vertex(corner.x, corner.y, corner.z, r, g, b, Math.min(1, strength[pj * (n + 1) + pi]), at(u, s, t), at(v, s, t),
						OverlayTexture.NO_OVERLAY, LightTexture.FULL_BRIGHT, face.nx, face.ny, face.nz);
				}
	}

	/** A value at a point across a face, from its corners': corner 0 at (0,0), 1 at (0,1), 2 at (1,1) and 3 at (1,0). */
	private static float at(float[] corner, float s, float t) {
		return (corner[0] * (1 - t) + corner[1] * t) * (1 - s) + (corner[3] * (1 - t) + corner[2] * t) * s;
	}

	// ------------------------------------------------------------------------------------------------ asking about it

	/** Whether the light makes a block glow now, for a lamp at {@code from} shining along {@code dir}. */
	boolean showsGlow(BlockPos pos, Vec3 from, Vec3 dir) {
		Lit block = lit.get(pos.asLong());
		if (block == null)
			return false;
		for (Face face : block.faces) {
			if (face.glowU == null)
				continue;
			for (int i = 0; i < 4; i++) {
				Vec3 to = new Vec3(pos.getX() + face.x[i] - from.x, pos.getY() + face.y[i] - from.y,
					pos.getZ() + face.z[i] - from.z);
				double far = Math.max(to.length(), 0.05);
				if (face.seen[i] * face.shows * UvLight.glow(far) * UvLight.cone(to.dot(dir) / far) > 0.1)
					return true;
			}
		}
		return false;
	}

	/** Whether the round lights of the last {@link #scanRound} make a block glow. */
	boolean showsGlowRound(BlockPos pos) {
		Lit block = lit.get(pos.asLong());
		if (block == null)
			return false;
		for (Face face : block.faces)
			if (face.glowU != null)
				for (float seen : face.seen)
					if (seen * face.shows > 0.1f)
						return true;
		return false;
	}
}
