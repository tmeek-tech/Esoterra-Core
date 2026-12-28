package com.mcremix.uv;

import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * How a UV Lamp's light travels (0.158.0): a wide soft-edged beam, strongest down its middle, that any solid block stops,
 * ordinary glass too. Mercury vapour's strongest line, 254 nanometres, goes through fused quartz, which is why the lamp's
 * tube is made of it, but not through window glass. Water, plants and whatever else has no solid shape let it by.
 * <p>
 * The light itself can't be seen. What shows is the little violet the vapour gives off with it, as far as
 * {@link #VIOLET_REACH}, and the minerals that glow in it, as far as {@link #REACH}. Drawing it is the client's
 * (client/uv); this is what the client and the tests share.
 */
public final class UvLight {
	/** How far from the lamp a mineral still glows, in blocks. */
	public static final double REACH = 16;
	/** How far the lamp's own faint violet light still shows on the rock, in blocks. */
	public static final double VIOLET_REACH = 12;
	/** Half the beam's angle, in degrees: at full strength within the first, nothing past the second. */
	public static final double INNER = 13, OUTER = 34;
	/**
	 * How far a small light that shines all round it makes a mineral glow, a mushroom's say (0.161.0,
	 * {@code #esoterra_core:gives_ultraviolet}), and how far one carried in a hand does.
	 */
	public static final double ROUND_REACH = 6, CARRIED_REACH = 5;
	/** The light a lamp set down gives the blocks round it: enough to find it by, too little to dim a glow. */
	public static final int BLOCK_LIGHT = 3;

	private static final double COS_INNER = Math.cos(Math.toRadians(INNER)), COS_OUTER = Math.cos(Math.toRadians(OUTER));

	private UvLight() {}

	/**
	 * How much of the beam's middle strength reaches a point whose direction from the lamp is at this cosine from the
	 * beam's: 1 near the middle, easing to 0 at its edge.
	 */
	public static float cone(double cos) {
		if (cos <= COS_OUTER)
			return 0;
		if (cos >= COS_INNER)
			return 1;
		float t = (float) ((cos - COS_OUTER) / (COS_INNER - COS_OUTER));
		return t * t * (3 - 2 * t);
	}

	/**
	 * How strongly a mineral {@code distance} blocks off glows: a glow is bright against dark rock however weak the light
	 * that sets it off, so it holds up to most of the reach and then fades.
	 */
	public static float glow(double distance) {
		return 1 - smooth((distance - REACH * 0.65) / (REACH * 0.35));
	}

	/** How strongly a mineral {@code distance} blocks from a small light that shines all round it glows, if that goes {@code reach} blocks. */
	public static float round(double distance, double reach) {
		return 1 - smooth((distance - reach * 0.45) / (reach * 0.55));
	}

	/** How brightly the lamp's violet light shows on rock {@code distance} blocks off: fast fading, as light does. */
	public static float violet(double distance) {
		if (distance >= VIOLET_REACH)
			return 0;
		double near = distance / 6.5, far = distance / VIOLET_REACH;
		return (float) ((1 - far * far) / (1 + near * near));
	}

	/**
	 * How much of a glow is left where the light is already this bright, 0 to 1: nearly all in the dark, a tenth in
	 * daylight. Fluorescence is no weaker by day, only drowned, which is why prospectors look for scheelite at night.
	 */
	public static float shows(float brightness) {
		return 1 - 0.9f * Mth.clamp(brightness, 0, 1);
	}

	private static float smooth(double t) {
		float c = (float) Mth.clamp(t, 0, 1);
		return c * c * (3 - 2 * c);
	}

	/**
	 * Whether the light gets from one point to another. The block it leaves from, the lamp's own, never stops it, and
	 * neither does the one it is going to, since the point is on its face.
	 */
	public static boolean clear(BlockGetter level, Vec3 from, Vec3 to, BlockPos target) {
		BlockPos start = BlockPos.containing(from);
		return BlockGetter.traverseBlocks(from, to, level, (blocks, pos) -> {
			if (pos.equals(start) || pos.equals(target))
				return null;
			return stops(blocks, pos, blocks.getBlockState(pos), from, to) ? Boolean.FALSE : null;
		}, blocks -> Boolean.TRUE);
	}

	/** Whether a block stops the light passing from one point to another through its space. */
	public static boolean stops(BlockGetter level, BlockPos pos, BlockState state, Vec3 from, Vec3 to) {
		if (state.isAir())
			return false;
		if (state.isCollisionShapeFullBlock(level, pos))
			return true;
		VoxelShape shape = state.getCollisionShape(level, pos);
		return !shape.isEmpty() && shape.clip(from, to, pos) != null;
	}
}
