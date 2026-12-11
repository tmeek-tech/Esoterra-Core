package com.mcremix.fluids;

import java.util.ArrayList;
import java.util.List;

import org.joml.Vector3f;

import com.mcremix.electrolysis.VatHolder;
import com.mcremix.fluids.FluidPartMaterial.Failure;
import com.mcremix.kinetics.AluminiumMelting;
import com.simibubi.create.content.fluids.tank.FluidTankBlock;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;

/**
 * Pipes, pumps, tanks, spouts and drains holding a fluid hotter than they are rated for (see {@link FluidHeat}): they
 * glow and smoke for about three seconds, then give way as their material does ({@link Failure}), and what they held
 * spills out of the gap. Aluminium ones take about five, as aluminium parts do, and melt.
 * <p>
 * The cold end (the distillation design, stage 4): a part that cannot take the cold ({@link FluidHeat#cracksInCold},
 * steel, iron and PVC) holding liquid air or liquid nitrogen ({@link FluidHeat#cryogenic}) frosts white with a creak of
 * cracking ice for about three seconds, then gives way: steel and iron burst as they do when too hot, and drop as items,
 * and PVC, brittle in that cold, shatters into nothing.
 * <p>
 * Liquid gallium (0.124.0; card 38's pick) in an aluminium part ({@link FluidHeat#crumbles}) gets in between the
 * aluminium's grains: the part sheds grey crumbs and creaks for about five seconds, as long as aluminium takes to melt,
 * then falls to pieces, nothing of it left, and what it held spills out of the gap.
 */
public class Overheating {
	/** How often, in ticks, a part checks what is in it, as kinetic limits are checked. */
	public static final int CHECK_INTERVAL = 5;
	/** About three seconds of glowing before it gives; each part takes up to a second more, so a line goes one by one. */
	public static final int GIVES_AFTER = 60;

	private static final DustParticleOptions GLOW = new DustParticleOptions(new Vector3f(1f, .42f, .12f), 1.2f);
	private static final DustParticleOptions FROST = new DustParticleOptions(new Vector3f(.92f, .96f, 1f), 1.1f);
	private static final DustParticleOptions GALLIUM = new DustParticleOptions(new Vector3f(.76f, .79f, .82f), .8f);
	/** Set while a part gives way to the cold rather than the heat, so PVC shatters rather than sags. */
	private static boolean cracking;
	/** Set while an aluminium part gives way to gallium rather than the heat, so it falls to pieces rather than melts. */
	private static boolean crumbling;

	/** Whether to check the part at {@code pos} this tick: on the server, every few ticks, spread over positions. */
	public static boolean due(Level level, BlockPos pos) {
		return level instanceof ServerLevel && (level.getGameTime() + pos.asLong()) % CHECK_INTERVAL == 0;
	}

	/**
	 * One check of a part {@code width} by {@code height} blocks from {@code pos}: counts up while it holds something too
	 * hot for it, showing it, and cools back down otherwise. Runs {@code giveWay} and returns 0 when it gives; otherwise returns the
	 * new count.
	 */
	public static int check(ServerLevel level, BlockPos pos, BlockState state, int width, int height, boolean tooHot,
		int ticks, Runnable giveWay) {
		return check(level, pos, state, width, height, tooHot, false, ticks, giveWay);
	}

	/**
	 * As {@link #check(ServerLevel, BlockPos, BlockState, int, int, boolean, int, Runnable)}, and {@code tooCold} when it
	 * holds something too cold for it: it frosts over rather than glowing, and gives way to the cold.
	 */
	public static int check(ServerLevel level, BlockPos pos, BlockState state, int width, int height, boolean tooHot,
		boolean tooCold, int ticks, Runnable giveWay) {
		if (tooCold && !tooHot) {
			ticks += CHECK_INTERVAL;
			int limit = GIVES_AFTER + (int) Math.floorMod(pos.asLong() * 31, 20L);
			frost(level, pos, width, height, ticks / (float) limit);
			if (ticks < limit)
				return ticks;
			cracking = true;
			try {
				giveWay.run();
			} finally {
				cracking = false;
			}
			return 0;
		}
		if (!tooHot)
			return Math.max(0, ticks - CHECK_INTERVAL * 2);
		ticks += CHECK_INTERVAL;
		Failure failure = FluidPartMaterial.failureOf(state);
		int limit = (failure == Failure.MELTS ? AluminiumMelting.MELTS_AFTER : GIVES_AFTER)
			+ (int) Math.floorMod(pos.asLong() * 31, 20L);
		warn(level, pos, width, height, failure, state, ticks / (float) limit);
		if (ticks < limit)
			return ticks;
		giveWay.run();
		return 0;
	}

	/**
	 * As {@link #check(ServerLevel, BlockPos, BlockState, int, int, boolean, boolean, int, Runnable)}, and
	 * {@code crumbles} when it holds something that crumbles it (0.124.0): with nothing too hot or too cold in it as well,
	 * it sheds crumbs rather than glowing, and falls to pieces.
	 */
	public static int check(ServerLevel level, BlockPos pos, BlockState state, int width, int height, boolean tooHot,
		boolean tooCold, boolean crumbles, int ticks, Runnable giveWay) {
		if (!crumbles || tooHot || tooCold)
			return check(level, pos, state, width, height, tooHot, tooCold, ticks, giveWay);
		ticks += CHECK_INTERVAL;
		int limit = AluminiumMelting.MELTS_AFTER + (int) Math.floorMod(pos.asLong() * 31, 20L);
		crumble(level, pos, width, height, state, ticks / (float) limit);
		if (ticks < limit)
			return ticks;
		crumbling = true;
		try {
			giveWay.run();
		} finally {
			crumbling = false;
		}
		return 0;
	}

	/** Grey crumbs falling off it, beads of gallium sweating through, and a dry creak that comes faster as it goes. */
	private static void crumble(ServerLevel level, BlockPos pos, int width, int height, BlockState state,
		float urgency) {
		double x = pos.getX() + width / 2d, y = pos.getY() + height / 2d, z = pos.getZ() + width / 2d;
		double spreadXZ = width * .3, spreadY = height * .3;
		int count = (int) ((2 + urgency * 5) * Math.min(4, Math.sqrt(width * width * height)));
		level.sendParticles(new BlockParticleOption(ParticleTypes.FALLING_DUST, state), x, y, z, count, spreadXZ,
			spreadY, spreadXZ, 0);
		if (urgency > .5f)
			level.sendParticles(GALLIUM, x, y, z, 1 + count / 3, spreadXZ, spreadY, spreadXZ, 0);
		if (level.random.nextFloat() < .3f + urgency * .6f)
			level.playSound(null, pos, SoundEvents.TUFF_HIT, SoundSource.BLOCKS, .3f + urgency * .5f,
				1.2f + urgency * .4f);
	}

	/** Frosting white, and a creak of cracking ice that comes faster as it goes, over a part {@code width} wide. */
	private static void frost(ServerLevel level, BlockPos pos, int width, int height, float urgency) {
		double x = pos.getX() + width / 2d, y = pos.getY() + height / 2d, z = pos.getZ() + width / 2d;
		double spreadXZ = width * .3, spreadY = height * .3;
		int count = (int) ((2 + urgency * 5) * Math.min(4, Math.sqrt(width * width * height)));
		level.sendParticles(FROST, x, y, z, count, spreadXZ, spreadY, spreadXZ, 0);
		level.sendParticles(ParticleTypes.SNOWFLAKE, x, y, z, 1 + count / 3, spreadXZ, spreadY, spreadXZ, .01);
		if (level.random.nextFloat() < .3f + urgency * .6f)
			level.playSound(null, pos, SoundEvents.GLASS_HIT, SoundSource.BLOCKS, .3f + urgency * .5f,
				.5f + urgency * .3f);
	}

	/** Glowing and smoking or dripping metal, or softening plastic, over a part {@code width} wide. */
	private static void warn(ServerLevel level, BlockPos pos, int width, int height, Failure failure, BlockState state,
		float urgency) {
		double x = pos.getX() + width / 2d, y = pos.getY() + height / 2d, z = pos.getZ() + width / 2d;
		double spreadXZ = width * .3, spreadY = height * .3;
		int count = (int) ((2 + urgency * 5) * Math.min(4, Math.sqrt(width * width * height)));
		float volume = .3f + urgency * .5f;
		switch (failure) {
			case BURSTS -> {
				level.sendParticles(GLOW, x, y, z, count, spreadXZ, spreadY, spreadXZ, 0);
				level.sendParticles(ParticleTypes.SMOKE, x, y, z, 1 + count / 2, spreadXZ, spreadY, spreadXZ, .01);
				level.playSound(null, pos, SoundEvents.BLASTFURNACE_FIRE_CRACKLE, SoundSource.BLOCKS, volume,
					.8f + urgency * .6f);
			}
			case MELTS -> {
				// glowing, and past halfway dripping the first of the metal
				level.sendParticles(GLOW, x, y, z, count, spreadXZ, spreadY, spreadXZ, 0);
				level.sendParticles(ParticleTypes.SMOKE, x, y, z, 1 + count / 3, spreadXZ, spreadY, spreadXZ, .01);
				if (urgency > .5f)
					level.sendParticles(ParticleTypes.FALLING_LAVA, x, pos.getY() + .1, z, 1, spreadXZ, 0, spreadXZ, 0);
				level.playSound(null, pos, SoundEvents.BLASTFURNACE_FIRE_CRACKLE, SoundSource.BLOCKS, volume,
					.8f + urgency * .6f);
			}
			case SAGS -> {
				// soft plastic dripping off it, and a thin acrid smoke
				level.sendParticles(new BlockParticleOption(ParticleTypes.FALLING_DUST, state), x, y, z, count,
					spreadXZ, spreadY, spreadXZ, 0);
				level.sendParticles(ParticleTypes.SMOKE, x, y, z, 1 + count / 3, spreadXZ, spreadY, spreadXZ, .01);
				level.playSound(null, pos, SoundEvents.HONEY_BLOCK_SLIDE, SoundSource.BLOCKS, volume,
					.6f + urgency * .3f);
			}
		}
	}

	/** One block giving way. What it held, if anything, is the caller's to spill after. */
	public static void giveWay(ServerLevel level, BlockPos pos, BlockState state) {
		double x = pos.getX() + .5, y = pos.getY() + .5, z = pos.getZ() + .5;
		Failure failure = FluidPartMaterial.failureOf(state);
		if (crumbling && failure == Failure.MELTS) {
			// aluminium gallium has got in between the grains of: it falls to pieces
			level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), x, y, z, 24, .3, .3, .3, .05);
			level.playSound(null, pos, SoundEvents.TUFF_BREAK, SoundSource.BLOCKS, .9f, 1.1f);
			level.destroyBlock(pos, false);
			return;
		}
		if (cracking && failure == Failure.SAGS) {
			// plastic gone brittle in the cold: it shatters
			level.sendParticles(FROST, x, y, z, 6, .25, .25, .25, 0);
			level.playSound(null, pos, SoundEvents.GLASS_BREAK, SoundSource.BLOCKS, .7f, 1.3f);
			level.destroyBlock(pos, false);
			return;
		}
		switch (failure) {
			case BURSTS -> {
				level.sendParticles(ParticleTypes.LARGE_SMOKE, x, y, z, 4, .2, .2, .2, .02);
				level.playSound(null, pos, SoundEvents.ANVIL_BREAK, SoundSource.BLOCKS, .6f, 1.4f);
				level.destroyBlock(pos, true);
			}
			case SAGS -> {
				level.sendParticles(ParticleTypes.LARGE_SMOKE, x, y, z, 3, .2, .2, .2, .02);
				level.playSound(null, pos, SoundEvents.SLIME_BLOCK_BREAK, SoundSource.BLOCKS, .8f, .6f);
				level.destroyBlock(pos, false);
			}
			case MELTS -> {
				// the metal runs down out of it and sets as rough aluminium where it lands
				level.removeBlock(pos, false);
				AluminiumMelting.melt(level, pos, AluminiumMelting.metalIn(state));
			}
		}
	}

	/** A spout, drain or the like giving way, and what it held spilling where it stood. */
	public static void giveWay(ServerLevel level, BlockPos pos, BlockState state, FluidStack held) {
		giveWay(level, pos, state);
		Spills.spill(level, List.of(pos), held);
	}

	/**
	 * A whole tank giving way, every block of it, and what it held spilling where it stood, from the bottom up. A vat's
	 * other liquids spill after its tank's own, out of the gap and beside it where that has filled the gap (0.46.1;
	 * before, they went with the vat as it broke up). An aluminium one's metal runs out after what it held, and sets on
	 * top of the spill or beside it.
	 */
	public static void giveWay(ServerLevel level, FluidTankBlockEntity controller) {
		BlockPos origin = controller.getBlockPos();
		int width = controller.getWidth();
		int height = controller.getHeight();
		// emptied first, so none of it moves into what is left of the tank as the blocks go
		FluidStack held = controller.getTankInventory().drain(Integer.MAX_VALUE, FluidAction.EXECUTE);
		List<FluidStack> others = ((VatHolder) controller).esoterra_core$vat().drainLiquids();
		List<BlockPos> spots = new ArrayList<>();
		// the gap, and round it, a level at a time from the bottom up
		List<BlockPos> beside = new ArrayList<>();
		for (int y = 0; y < height; y++) {
			for (int x = 0; x < width; x++)
				for (int z = 0; z < width; z++)
					spots.add(origin.offset(x, y, z));
			for (int x = 0; x < width; x++)
				for (int z = 0; z < width; z++)
					beside.add(origin.offset(x, y, z));
			for (int x = -1; x <= width; x++)
				for (int z = -1; z <= width; z++)
					if (x < 0 || z < 0 || x == width || z == width)
						beside.add(origin.offset(x, y, z));
		}
		List<BlockPos> melted = new ArrayList<>();
		int metal = 0;
		for (BlockPos pos : spots) {
			BlockState state = level.getBlockState(pos);
			if (!FluidTankBlock.isTank(state))
				continue;
			if (FluidPartMaterial.failureOf(state) == Failure.MELTS && !crumbling) {
				level.removeBlock(pos, false);
				metal = AluminiumMelting.metalIn(state);
				melted.add(pos);
			} else
				giveWay(level, pos, state);
		}
		Spills.spill(level, spots, held);
		for (FluidStack other : others)
			Spills.spill(level, beside, other);
		for (BlockPos pos : melted)
			AluminiumMelting.melt(level, pos, metal);
	}
}
