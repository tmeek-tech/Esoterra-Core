package com.mcremix.pile;

import com.mcremix.registry.ModPile;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/**
 * A block of graphite (0.132.0): machined bars, laid like logs. A pile run hot glows on its outside (0.139.0, for
 * Taran's "the pile is still just a big grey box"): past 525 C dull red, past 700 cherry, past 900 orange, the colours
 * of heat VISUAL_STYLE gives, so a pile with its rods pulled too far shows it before its cans burst. A face glows from
 * its middle out, as the flux inside it does: the pile's full glow in the middle, a step less toward its edges and two
 * at its corners ({@link #glowAt}), so it reads as heat coming through the graphite and not as a wall of red brick. Its
 * running pile sets the glow on the graphite that shows ({@link #glow}); a block whose pile has gone or cooled cools by
 * itself.
 */
public class GraphiteBlock extends RotatedPillarBlock {
	/** How it glows, 0 to 3, by the pile's graphite: the steps of a can's ({@link FuelChannelBlock#HEATS_FROM}). */
	public static final IntegerProperty HEAT = FuelChannelBlock.HEAT;
	/** The light each glow gives. */
	private static final int[] LIGHT = { 0, 3, 6, 9 };

	public GraphiteBlock(Properties properties) {
		super(properties);
		registerDefaultState(defaultBlockState().setValue(HEAT, 0));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder.add(HEAT));
	}

	public static int lightLevel(BlockState state) {
		return LIGHT[state.getValue(HEAT)];
	}

	/** Glowing, it checks now and then that it still should, and cools if its pile has gone or cooled. */
	@Override
	public boolean isRandomlyTicking(BlockState state) {
		return state.getValue(HEAT) > 0;
	}

	@Override
	@SuppressWarnings("deprecation")
	public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		PileCore core = Piles.at(level, pos);
		int was = state.getValue(HEAT);
		int now = core == null ? 0 : glowAt(core.pile(), pos, core.glowing());
		if (now != was)
			level.setBlock(pos, state.setValue(HEAT, now), Block.UPDATE_CLIENTS);
	}

	/**
	 * How a block of graphite at {@code pos} on the outside of {@code pile} glows when the pile glows {@code heat}: by
	 * the flux at it against the flux in the middle of the pile's brightest face, the full glow from 0.7 of that, a step
	 * less from 0.4 and two less under it. Five blocks a side, a face's middle nine glow full, its edges a step less and
	 * its corners two; eight a side, its middle sixteen glow full.
	 */
	static int glowAt(Pile pile, BlockPos pos, int heat) {
		if (heat <= 0)
			return 0;
		double share = pile.fluxAt(pos) / brightest(pile);
		return Math.max(0, heat - (share >= 0.7 ? 0 : share >= 0.4 ? 1 : 2));
	}

	/** The flux in the middle of the pile's brightest face: the block in from its edge one way, in the middle the others. */
	private static double brightest(Pile pile) {
		int x = pile.sizeX(), y = pile.sizeY(), z = pile.sizeZ();
		return Math.max(PileModel.cosine(0, x) * middle(y) * middle(z),
			Math.max(middle(x) * PileModel.cosine(0, y) * middle(z), middle(x) * middle(y) * PileModel.cosine(0, z)));
	}

	private static double middle(int n) {
		return PileModel.cosine(n / 2, n);
	}

	/**
	 * Sets the glow of {@code heat} on the graphite of {@code pile} that shows, each block by where it is ({@link
	 * #glowAt}): every block of it with something beside it that is no part of the pile (the air round it, a shaft for
	 * rods, a boiler on top). The graphite inside, which nobody sees, is left as it is.
	 */
	static void glow(ServerLevel level, Pile pile, int heat) {
		LongOpenHashSet blocks = pile.blocks;
		BlockPos.MutableBlockPos beside = new BlockPos.MutableBlockPos();
		for (long at : blocks) {
			BlockPos pos = BlockPos.of(at);
			if (!level.isLoaded(pos))
				continue;
			BlockState state = level.getBlockState(pos);
			if (!state.is(ModPile.GRAPHITE_BLOCK.get()))
				continue;
			int glow = glowAt(pile, pos, heat);
			if (state.getValue(HEAT) == glow)
				continue;
			boolean shows = false;
			for (Direction side : Direction.values())
				if (!blocks.contains(beside.setWithOffset(pos, side).asLong())) {
					shows = true;
					break;
				}
			if (shows)
				level.setBlock(pos, state.setValue(HEAT, glow), Block.UPDATE_CLIENTS);
		}
	}
}
