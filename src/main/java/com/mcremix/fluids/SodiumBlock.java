package com.mcremix.fluids;

import java.util.function.Supplier;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;

import org.joml.Vector3f;

/**
 * Molten sodium poured out (Taran, stage 5: a bang and a fire). Wherever it touches water, above, below or beside, it
 * goes up at once with a bang and a burst of flame: the sodium is gone, anything close is hurt and set alight, and fire
 * catches round about, but no block is broken. Molten potassium (0.122.0, card 28's pick) does the same, harder, as a
 * creeper does, and its flame burns lilac, the colour potassium gives a flame.
 */
public class SodiumBlock extends LiquidBlock {
	/** How hard sodium goes off: a creeper's is 3. */
	public static final float BANG = 2;
	/** How hard potassium goes off (0.122.0): as hard as a creeper, and still no block broken. */
	public static final float POTASSIUM_BANG = 3;
	/** Potassium's flame, lilac, as red, green and blue. */
	private static final Vector3f LILAC = new Vector3f(0.78f, 0.6f, 1f);

	private final float bang;
	private final boolean lilac;

	public SodiumBlock(Supplier<? extends FlowingFluid> fluid, Properties props) {
		this(fluid, props, BANG, false);
	}

	public SodiumBlock(Supplier<? extends FlowingFluid> fluid, Properties props, float bang, boolean lilac) {
		super(fluid, props);
		this.bang = bang;
		this.lilac = lilac;
	}

	@Override
	public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean moving) {
		super.onPlace(state, level, pos, oldState, moving);
		checkSoon(level, pos);
	}

	@Override
	public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos from, boolean moving) {
		super.neighborChanged(state, level, pos, block, from, moving);
		checkSoon(level, pos);
	}

	// a tick later, not while the block is still being placed or updated
	private void checkSoon(Level level, BlockPos pos) {
		if (!level.isClientSide && touchesWater(level, pos))
			level.scheduleTick(pos, this, 1);
	}

	@Override
	public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		if (touchesWater(level, pos))
			goOff(level, pos, bang, lilac);
	}

	public static boolean touchesWater(Level level, BlockPos pos) {
		for (Direction side : Direction.values())
			if (level.getFluidState(pos.relative(side)).is(FluidTags.WATER))
				return true;
		return false;
	}

	/** The sodium at {@code pos} meets water: a bang and a burst of fire, and nothing broken. */
	public static void goOff(ServerLevel level, BlockPos pos) {
		goOff(level, pos, BANG, false);
	}

	/**
	 * Sodium or potassium at {@code pos} meets water: a bang as hard as {@code bang} and a burst of fire, lilac for
	 * potassium, and nothing broken.
	 */
	public static void goOff(ServerLevel level, BlockPos pos, float bang, boolean lilac) {
		// air, not removeBlock, which would put the sodium's own fluid back
		level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
		double x = pos.getX() + .5, y = pos.getY() + .5, z = pos.getZ() + .5;
		level.explode(null, x, y, z, bang, true, Level.ExplosionInteraction.NONE);
		if (lilac) {
			level.sendParticles(new DustParticleOptions(LILAC, 2f), x, y + .3, z, 40, .7, .5, .7, 0);
			level.sendParticles(ParticleTypes.FLAME, x, y + .3, z, 16, .5, .4, .5, 0.02);
		}
	}
}
