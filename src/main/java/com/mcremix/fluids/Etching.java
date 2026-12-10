package com.mcremix.fluids;

import org.joml.Vector3f;

import com.mcremix.registry.ModTags;
import com.simibubi.create.content.fluids.pipes.GlassFluidPipeBlock;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.fluids.FluidStack;

/**
 * Hydrofluoric acid eats glass (0.116.0, the silicon wafers' cards): it is what an etched wafer's oxide is opened with,
 * and it etches any other glass just as readily, which is why the real acid is kept in steel and plastic. A windowed
 * pipe with it flowing through fizzes as its window clouds over, and about two seconds later the window gives way: the
 * pipe comes apart, giving back the pipe it was made from, and what flows spills out of the gap as from any open end.
 * Lab glass holding it cracks at once and shatters as cracked glass does ({@code LabGlass.check}), and a hand flask won't
 * take it. The fluids that do it are tagged {@code esoterra_core:etches_glass}.
 */
public final class Etching {
	/** About two seconds of fizzing before a window gives; each pipe takes up to a second more, so a line goes one by one. */
	public static final int GIVES_AFTER = 40;

	/** The pale fume off glass being eaten. */
	private static final DustParticleOptions FUME = new DustParticleOptions(new Vector3f(.88f, .93f, .9f), .9f);

	private Etching() {}

	/** Whether a fluid eats glass: its {@code esoterra_core:etches_glass} tag. */
	public static boolean etchesGlass(Fluid fluid) {
		return fluid.is(ModTags.Fluids.ETCHES_GLASS);
	}

	public static boolean etchesGlass(FluidStack stack) {
		return !stack.isEmpty() && etchesGlass(stack.getFluid());
	}

	/** Whether a pipe has a window to eat: Create's glass pipe, and every windowed pipe of this mod's metals. */
	public static boolean windowed(BlockState state) {
		return state.getBlock() instanceof GlassFluidPipeBlock;
	}

	/**
	 * One check of a windowed pipe, every {@link Overheating#CHECK_INTERVAL} ticks: counts up while {@code etching},
	 * fizzing harder as it goes, and back down otherwise. Returns the new count, or -1 once the window has given way.
	 */
	public static int check(ServerLevel level, BlockPos pos, BlockState state, boolean etching, int ticks) {
		if (!etching)
			return Math.max(0, ticks - Overheating.CHECK_INTERVAL * 2);
		ticks += Overheating.CHECK_INTERVAL;
		int limit = GIVES_AFTER + (int) Math.floorMod(pos.asLong() * 31, 20L);
		fizz(level, pos, ticks / (float) limit);
		if (ticks < limit)
			return ticks;
		giveWay(level, pos, state);
		return -1;
	}

	/** A pale fume and a fizz, with the creak of the glass thinning as it nears the end. */
	private static void fizz(ServerLevel level, BlockPos pos, float urgency) {
		double x = pos.getX() + .5, y = pos.getY() + .5, z = pos.getZ() + .5;
		int count = (int) (2 + urgency * 5);
		level.sendParticles(FUME, x, y, z, count, .22, .22, .22, 0);
		level.sendParticles(ParticleTypes.BUBBLE_POP, x, y, z, 1 + count / 3, .2, .2, .2, .01);
		level.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, .12f + urgency * .2f,
			1.7f + level.random.nextFloat() * .3f);
		if (urgency > .5f && level.random.nextFloat() < urgency)
			level.playSound(null, pos, SoundEvents.GLASS_HIT, SoundSource.BLOCKS, .3f + urgency * .4f, .6f + urgency * .3f);
	}

	/** The window gives way: the glass breaks and the pipe comes apart, dropping the pipe it was made from. */
	public static void giveWay(ServerLevel level, BlockPos pos, BlockState state) {
		double x = pos.getX() + .5, y = pos.getY() + .5, z = pos.getZ() + .5;
		level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.GLASS.defaultBlockState()), x, y, z, 16,
			.2, .2, .2, .05);
		level.sendParticles(FUME, x, y, z, 6, .25, .25, .25, 0);
		level.playSound(null, pos, SoundEvents.GLASS_BREAK, SoundSource.BLOCKS, .8f, 1.2f);
		level.destroyBlock(pos, true);
	}
}
