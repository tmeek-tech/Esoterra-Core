package com.mcremix.pegmatites;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * A block of lithium (0.128.0). Beside water it fizzes, and the water slowly eats it away into lithium hydroxide: each
 * time the game picks it to tick, one time in {@link #DISSOLVES} it is gone, a few minutes on average. Kept dry it
 * keeps, as lithium oiled or sealed does.
 */
public class LithiumBlock extends Block {
	/** One random tick in this many, by water, eats it away. */
	public static final int DISSOLVES = 2;

	public LithiumBlock(Properties properties) {
		super(properties);
	}

	@Override
	public boolean isRandomlyTicking(BlockState state) {
		return true;
	}

	@Override
	public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		Direction wet = waterSide(level, pos);
		if (wet == null)
			return;
		// the fizz is in the water, against the face it eats into
		LithiumFizz.fizz(level, Vec3.atCenterOf(pos).relative(wet, .7), 2);
		if (random.nextInt(DISSOLVES) == 0)
			level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
	}

	@Override
	public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
		Direction wet = waterSide(level, pos);
		if (wet == null || random.nextInt(2) != 0)
			return;
		Vec3 face = Vec3.atCenterOf(pos).relative(wet, .55);
		for (int i = 0; i < 3; i++)
			level.addParticle(ParticleTypes.BUBBLE, face.x + (random.nextDouble() - .5) * .8,
				face.y + (random.nextDouble() - .5) * .8, face.z + (random.nextDouble() - .5) * .8, 0, .06, 0);
	}

	/** A side of {@code pos} that has water against it, or null if none. */
	private static Direction waterSide(Level level, BlockPos pos) {
		for (Direction side : Direction.values())
			if (level.getFluidState(pos.relative(side)).is(FluidTags.WATER))
				return side;
		return null;
	}
}
