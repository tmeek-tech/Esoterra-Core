package com.mcremix.pockets;

import com.mcremix.ores.LooseLumpsBlock;

import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Crystals lying loose (0.170.0), one to three to a block: what weather broke off a pocket's outcrop and rain carried
 * downhill, so there are more of them the nearer the outcrop is, and what fell to the floors of the caves about a pocket.
 * Miners call such pieces float, and follow them uphill to the vein. Each is the mineral's own item, picked up by hand at
 * once and set back down, and they glint wherever there is light to.
 */
public class LooseCrystalBlock extends LooseLumpsBlock {
	/** Each count's pieces facing north, boxed round the spots tools/shape_pockets.py lays them in (SPOTS). */
	private static final int[][][] PIECES_AT = {
		{ { 4, 4, 12, 12, 4 } },
		{ { 2, 3, 9, 10, 4 }, { 8, 8, 14, 14, 4 } },
		{ { 1, 2, 7, 8, 4 }, { 9, 3, 15, 9, 4 }, { 5, 9, 11, 15, 4 } } };
	/** The least light they glint in. */
	private static final int LIGHT = 7;

	private final int glint;

	public LooseCrystalBlock(Properties properties, int glint) {
		super(properties, PIECES_AT);
		this.glint = glint;
	}

	@Override
	public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
		if (level.getMaxLocalRawBrightness(pos) >= LIGHT)
			Glints.on(level, state.getShape(level, pos).bounds().move(pos), random, glint);
	}
}
