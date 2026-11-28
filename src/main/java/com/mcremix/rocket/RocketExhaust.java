package com.mcremix.rocket;

import java.util.List;

import javax.annotation.Nullable;

import com.mcremix.moon.Moon;
import com.mcremix.moon.RegolithBlock;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * What a burning engine's exhaust does to whatever it plays on, up to {@link #REACH} blocks below the nozzle: grass and
 * paths scorch to dirt, plants burn away, snow and ice melt, wood and anything else that burns catches fire (where
 * there is air), footprints in regolith blow away, and anything standing in it burns. Stone, concrete and steel take it,
 * so a pad of them is the floor to launch from.
 */
public final class RocketExhaust {
	public static final int REACH = 8;

	private RocketExhaust() {}

	/** One tick of every nozzle's exhaust; {@code rocket} and its riders are never hurt by their own. */
	public static void blast(ServerLevel level, @Nullable Entity rocket, List<Vec3> mouths) {
		for (Vec3 mouth : mouths) {
			BlockPos nozzle = BlockPos.containing(mouth.x, mouth.y + 0.5, mouth.z);
			for (int down = 1; down <= REACH; down++) {
				BlockPos at = nozzle.below(down);
				if (at.getY() < level.getMinBuildHeight())
					break;
				BlockState state = level.getBlockState(at);
				if (state.isAir())
					continue;
				if (level.random.nextInt(4) == 0)
					scorch(level, at, state);
				break;
			}
			AABB plume = new AABB(mouth.x - 0.6, mouth.y - REACH, mouth.z - 0.6, mouth.x + 0.6, mouth.y, mouth.z + 0.6);
			for (Entity entity : level.getEntities(rocket, plume, e -> e.isAlive() && !(e instanceof RocketEntity)
				&& (rocket == null || e.getRootVehicle() != rocket))) {
				entity.hurt(level.damageSources().inFire(), 4);
				if (!Moon.isAirless(level))
					entity.setSecondsOnFire(4);
			}
		}
	}

	static void scorch(ServerLevel level, BlockPos pos, BlockState state) {
		boolean air = !Moon.isAirless(level);
		if (state.is(Blocks.GRASS_BLOCK) || state.is(Blocks.PODZOL) || state.is(Blocks.MYCELIUM)
			|| state.is(Blocks.DIRT_PATH) || state.is(Blocks.FARMLAND)) {
			level.setBlock(pos, Blocks.DIRT.defaultBlockState(), Block.UPDATE_ALL);
			return;
		}
		if (state.is(BlockTags.SNOW) || state.is(Blocks.SNOW) || state.is(Blocks.POWDER_SNOW)) {
			level.removeBlock(pos, false);
			return;
		}
		if (state.is(Blocks.ICE) || state.is(Blocks.FROSTED_ICE)) {
			level.setBlock(pos, level.dimensionType().ultraWarm() ? Blocks.AIR.defaultBlockState()
				: Blocks.WATER.defaultBlockState(), Block.UPDATE_ALL);
			return;
		}
		if (state.getBlock() instanceof RegolithBlock && state.getValue(RegolithBlock.FOOTPRINTS) != RegolithBlock.Footprints.NONE) {
			level.setBlock(pos, state.setValue(RegolithBlock.FOOTPRINTS, RegolithBlock.Footprints.NONE),
				Block.UPDATE_CLIENTS);
			return;
		}
		// plants and anything else it blows away
		if (state.canBeReplaced() && state.getFluidState().isEmpty() && !(state.getBlock() instanceof BaseFireBlock)) {
			level.removeBlock(pos, false);
			return;
		}
		if (air && state.isFlammable(level, pos, Direction.UP)) {
			BlockPos above = pos.above();
			if (level.getBlockState(above).isAir())
				level.setBlock(above, BaseFireBlock.getState(level, above), Block.UPDATE_ALL);
		}
	}
}
