package com.mcremix.fluids;

import java.util.function.Supplier;

import org.joml.Vector3f;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.material.FlowingFluid;

/**
 * Molten rubidium and caesium poured out (0.128.0, cards 62 and 63's picks). Out of their pipes they catch fire in the
 * air at once, as both do, burning in their own flame's colour, setting alight anything that stands in them or burns
 * beside them, and burning away in about {@link #BURN_EVERY five seconds} a pool into a white smoke of their oxides.
 * Where they touch water they go off at once, harder than potassium ({@link SodiumBlock}): rubidium in a red-violet
 * flame, breaking nothing, and caesium as hard as TNT, breaking blocks as TNT does.
 */
public class AlkaliMetalBlock extends LiquidBlock {
	/**
	 * How hard rubidium goes off in water: harder than potassium's creeper (3), short of caesium's TNT, and still
	 * breaking nothing.
	 */
	public static final float RUBIDIUM_BANG = 3.5f;
	/** How hard caesium goes off: as hard as TNT, and it breaks blocks as TNT does. */
	public static final float CAESIUM_BANG = 4;
	/** The colours rubidium and caesium give a flame, as red, green and blue: red-violet and blue-violet. */
	public static final Vector3f RUBIDIUM_FLAME = new Vector3f(0.86f, 0.36f, 0.62f);
	public static final Vector3f CAESIUM_FLAME = new Vector3f(0.56f, 0.52f, 1f);
	/** Ticks between a burning pool's flickers; at each, one source in {@link #BURNS_OUT} burns away: about 5 s. */
	public static final int BURN_EVERY = 10;
	public static final int BURNS_OUT = 10;

	private final float bang;
	private final boolean breaks;
	private final Vector3f flame;

	public AlkaliMetalBlock(Supplier<? extends FlowingFluid> fluid, Properties props, float bang, boolean breaks,
		Vector3f flame) {
		super(fluid, props);
		this.bang = bang;
		this.breaks = breaks;
		this.flame = flame;
	}

	public static AlkaliMetalBlock rubidium(Supplier<? extends FlowingFluid> fluid, Properties props) {
		return new AlkaliMetalBlock(fluid, props, RUBIDIUM_BANG, false, RUBIDIUM_FLAME);
	}

	public static AlkaliMetalBlock caesium(Supplier<? extends FlowingFluid> fluid, Properties props) {
		return new AlkaliMetalBlock(fluid, props, CAESIUM_BANG, true, CAESIUM_FLAME);
	}

	@Override
	public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean moving) {
		super.onPlace(state, level, pos, oldState, moving);
		if (level instanceof ServerLevel server)
			tickNext(server, pos);
	}

	@Override
	public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos from, boolean moving) {
		super.neighborChanged(state, level, pos, block, from, moving);
		if (level instanceof ServerLevel server && SodiumBlock.touchesWater(level, pos))
			tickNext(server, pos);
	}

	/**
	 * A tick next tick: its first flicker, or water met. Burning, it always has a tick waiting {@link #BURN_EVERY}
	 * ahead, and the game drops a second tick for the same block, so water meeting it clears that one first: it goes
	 * off at once, not at its next flicker.
	 */
	private void tickNext(ServerLevel level, BlockPos pos) {
		if (SodiumBlock.touchesWater(level, pos))
			level.getBlockTicks().clearArea(new BoundingBox(pos));
		level.scheduleTick(pos, this, 1);
	}

	@Override
	public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		if (SodiumBlock.touchesWater(level, pos)) {
			goOff(level, pos, bang, breaks, flame);
			return;
		}
		burn(level, pos, state, random);
	}

	/**
	 * A flicker of its burning: flame and smoke over it, now and then fire beside it where something can burn, and a
	 * source burnt away one time in {@link #BURNS_OUT}. What runs from a source goes when the source does.
	 */
	private void burn(ServerLevel level, BlockPos pos, BlockState state, RandomSource random) {
		double x = pos.getX() + .5, y = pos.getY() + .6, z = pos.getZ() + .5;
		level.sendParticles(new DustParticleOptions(flame, 1.4f), x, y, z, 4, .3, .1, .3, 0);
		level.sendParticles(ParticleTypes.FLAME, x, y, z, 2, .3, .1, .3, .01);
		level.sendParticles(ParticleTypes.SMOKE, x, y + .3, z, 2, .25, .1, .25, .02);
		if (random.nextInt(4) == 0)
			level.playSound(null, pos, SoundEvents.FIRE_AMBIENT, SoundSource.BLOCKS, .6f, 1.3f);
		if (random.nextInt(3) == 0) {
			Direction side = Direction.from2DDataValue(random.nextInt(4));
			BlockPos beside = random.nextBoolean() ? pos.above() : pos.relative(side);
			if (level.isEmptyBlock(beside) && BaseFireBlock.canBePlacedAt(level, beside, side))
				level.setBlockAndUpdate(beside, BaseFireBlock.getState(level, beside));
		}
		if (state.getFluidState().isSource() && random.nextInt(BURNS_OUT) == 0) {
			level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
			level.sendParticles(ParticleTypes.CLOUD, x, y + .2, z, 8, .3, .2, .3, .02);
			level.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, .5f, 1.6f);
			return;
		}
		level.scheduleTick(pos, this, BURN_EVERY);
	}

	@Override
	public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
		super.entityInside(state, level, pos, entity);
		if (!level.isClientSide && !entity.fireImmune())
			entity.setSecondsOnFire(5);
	}

	/**
	 * Rubidium or caesium at {@code pos} meets water: a bang as hard as {@code bang}, breaking blocks if {@code breaks},
	 * and a burst of fire in {@code flame}'s colour.
	 */
	public static void goOff(ServerLevel level, BlockPos pos, float bang, boolean breaks, Vector3f flame) {
		// air, not removeBlock, which would put the metal's own fluid back
		level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
		double x = pos.getX() + .5, y = pos.getY() + .5, z = pos.getZ() + .5;
		level.explode(null, x, y, z, bang, true,
			breaks ? Level.ExplosionInteraction.TNT : Level.ExplosionInteraction.NONE);
		level.sendParticles(new DustParticleOptions(flame, 2f), x, y + .3, z, 48, .8, .6, .8, 0);
		level.sendParticles(ParticleTypes.FLAME, x, y + .3, z, 20, .6, .4, .6, 0.03);
	}
}
