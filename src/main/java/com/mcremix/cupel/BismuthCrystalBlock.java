package com.mcremix.cupel;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A bismuth crystal (0.121.0, the element goal's first stage, card 19's pick): what molten bismuth grows into left to
 * set slowly in a basin. Its edges grow faster than its faces, so it is a hopper crystal, square terraces stepping down
 * into a hollow middle, under a skin of oxide a few hundred atoms thick that shows a different colour wherever its
 * thickness differs. It sets down as a block, for show, and melts back into its bismuth.
 */
public class BismuthCrystalBlock extends Block {
	/**
	 * Its boxes as tools/gen_old_metals.py models them, in pixels: a slab two high, then square rings, each higher and
	 * narrower-walled, round a hollow that steps down to the slab.
	 */
	public static final float[][] BOXES = boxes();
	private static final VoxelShape SHAPE = shape();

	public BismuthCrystalBlock(Properties properties) {
		super(properties);
	}

	/** The slab and the three rings: the outer edge 2 px in, its walls 5, 4 and 2 px thick going up. */
	private static float[][] boxes() {
		float o = 2;
		float[][] rings = { { 2, 4, 7 }, { 4, 6, 6 }, { 6, 8, 4 } };
		float[][] out = new float[1 + rings.length * 4][];
		out[0] = new float[] { o, 0, o, 16 - o, 2, 16 - o };
		int n = 1;
		for (float[] r : rings) {
			float y0 = r[0], y1 = r[1], i = r[2];
			out[n++] = new float[] { o, y0, o, 16 - o, y1, i };
			out[n++] = new float[] { o, y0, 16 - i, 16 - o, y1, 16 - o };
			out[n++] = new float[] { o, y0, i, i, y1, 16 - i };
			out[n++] = new float[] { 16 - i, y0, i, 16 - o, y1, 16 - i };
		}
		return out;
	}

	private static VoxelShape shape() {
		VoxelShape shape = Shapes.empty();
		for (float[] b : BOXES)
			shape = Shapes.or(shape, Block.box(b[0], b[1], b[2], b[3], b[4], b[5]));
		return shape.optimize();
	}

	@Override
	@SuppressWarnings("deprecation")
	public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPE;
	}

	@Override
	@SuppressWarnings("deprecation")
	public boolean isPathfindable(BlockState state, BlockGetter level, BlockPos pos, PathComputationType type) {
		return false;
	}
}
