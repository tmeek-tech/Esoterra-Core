package com.mcremix.fluids;

import java.util.function.Supplier;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.FluidState;

/**
 * Warm or cold water, or hot coolant, poured into the world, from a bucket, an open pipe end or a hose pulley: out of
 * the pipes it soon takes the temperature of everything around it, so it turns straight into what it is at that
 * temperature ({@link Chemical#poursAs}), plain water or coolant, as deep as it was. Water boils off where plain water
 * would, in the Nether and on the moon.
 */
public class AmbientLiquidBlock extends LiquidBlock {
	private final Supplier<FlowingFluid> becomes;

	public AmbientLiquidBlock(Supplier<? extends FlowingFluid> fluid, Supplier<FlowingFluid> becomes, Properties properties) {
		super(fluid, properties);
		this.becomes = becomes;
	}

	@Override
	public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean isMoving) {
		super.onPlace(state, level, pos, oldState, isMoving);
		if (!level.isClientSide)
			level.scheduleTick(pos, this, 1);
	}

	@Override
	public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		FluidState fluid = state.getFluidState();
		FlowingFluid into = becomes.get();
		if (level.dimensionType().ultraWarm() && into.is(FluidTags.WATER)) {
			// as a water bucket emptied there does; set to air, as removing a liquid's block only puts the liquid back
			level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
			level.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, .5f,
				2.6f + (random.nextFloat() - random.nextFloat()) * .8f);
			level.sendParticles(ParticleTypes.LARGE_SMOKE, pos.getX() + .5, pos.getY() + .5, pos.getZ() + .5, 8, .3, .3,
				.3, 0);
			return;
		}
		FluidState settled = fluid.isSource() ? into.getSource(false)
			: into.getFlowing(fluid.getAmount(), fluid.getValue(FlowingFluid.FALLING));
		level.setBlockAndUpdate(pos, settled.createLegacyBlock());
	}
}
