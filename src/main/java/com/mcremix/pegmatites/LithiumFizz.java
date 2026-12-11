package com.mcremix.pegmatites;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.Set;

import org.joml.Vector3f;

import com.mcremix.fluids.MoltenMetal;
import com.mcremix.fluids.SodiumBlock;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;

/**
 * Lithium meets water (0.128.0, card 63's pick: lithium fizzes). The lightest of the alkali metals is the mildest: it
 * floats, fizzing steadily as the water takes it into lithium hydroxide and gives off hydrogen, and never goes off as
 * sodium does. A spill of molten lithium fizzes away the moment water touches it ({@link #fizzAway}); a block of it
 * beside water is eaten away in a few minutes ({@link LithiumBlock}), and ingots or nuggets dropped in water a piece a
 * second ({@link LithiumItem}). Hot as a spill is, the hydrogen catches now and then in lithium's crimson flame.
 */
public final class LithiumFizz {
	/** The colour lithium gives a flame, crimson, as red, green and blue. */
	public static final Vector3f CRIMSON = new Vector3f(0.86f, 0.1f, 0.24f);
	/** A spill fizzes away this many blocks of it at most. */
	private static final int MAX_SPILL = 64;

	private LithiumFizz() {}

	/**
	 * Molten lithium touching water at {@code touching}: the whole spill joined to it fizzes away, source and all, in a
	 * rush of bubbles and steam, its hydrogen flaring crimson.
	 */
	public static void fizzAway(ServerLevel level, BlockPos touching) {
		Set<BlockPos> seen = new HashSet<>();
		Deque<BlockPos> frontier = new ArrayDeque<>();
		frontier.add(touching);
		seen.add(touching);
		int gone = 0;
		while (!frontier.isEmpty() && gone < MAX_SPILL) {
			BlockPos at = frontier.poll();
			if (!isLithium(level.getFluidState(at)))
				continue;
			level.setBlock(at, Blocks.AIR.defaultBlockState(), 3);
			gone++;
			for (Direction d : Direction.values()) {
				BlockPos next = at.relative(d);
				if (seen.add(next))
					frontier.add(next);
			}
		}
		fizz(level, Vec3.atCenterOf(touching), Math.max(1, gone));
		level.sendParticles(new DustParticleOptions(CRIMSON, 1.5f), touching.getX() + .5, touching.getY() + .8,
			touching.getZ() + .5, 12, .4, .3, .4, 0);
		level.playSound(null, touching, SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, .4f, 1.6f);
	}

	/** A fizz at {@code at}: bubbles and a little steam, louder the more lithium went. */
	public static void fizz(ServerLevel level, Vec3 at, int strength) {
		int n = Math.min(40, 6 + 4 * strength);
		level.sendParticles(ParticleTypes.BUBBLE, at.x, at.y, at.z, n, .35, .25, .35, .05);
		level.sendParticles(ParticleTypes.BUBBLE_POP, at.x, at.y + .3, at.z, n / 2, .35, .2, .35, .02);
		level.sendParticles(ParticleTypes.CLOUD, at.x, at.y + .5, at.z, Math.max(2, n / 6), .3, .1, .3, .01);
		level.playSound(null, at.x, at.y, at.z, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS,
			Math.min(1f, .3f + .05f * strength), 1.5f);
	}

	/** Whether {@code pos} has water on any side of it, as sodium checks ({@link SodiumBlock#touchesWater}). */
	public static boolean touchesWater(ServerLevel level, BlockPos pos) {
		return SodiumBlock.touchesWater(level, pos);
	}

	private static boolean isLithium(FluidState fluid) {
		return !fluid.isEmpty() && MoltenMetal.LITHIUM.fluid().isSame(fluid.getType());
	}
}
