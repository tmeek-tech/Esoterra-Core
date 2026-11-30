package com.mcremix.ponder;

import com.mcremix.assembly.Blueprint;

import net.createmod.ponder.api.element.WorldSectionElement;
import net.createmod.ponder.api.level.PonderLevel;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Multiblocks built a block at a time, in Ponder (0.63.0; of ordinary blocks only since 0.70.0): a scene's schematic
 * holds the formed multiblock, so the scene first lays the blocks it is built of in its place, out of sight, shows them
 * going in a few at a time, and puts the formed blocks back once the last is in, as the game does.
 */
final class Assembling {
	private Assembling() {}

	/**
	 * Lays the blocks a multiblock at {@code origin} is built of in place of the formed one, its open cells cleared, out
	 * of sight until shown; pipes, girders and bars join up with each other as they would for a player.
	 */
	static void unform(SceneBuilder scene, Blueprint blueprint, BlockPos origin, Direction facing) {
		scene.addInstruction(ponder -> {
			PonderLevel level = ponder.getWorld();
			for (int part = 0; part < blueprint.parts(); part++)
				level.setBlockAndUpdate(blueprint.at(origin, part, facing), blueprint.unformedState(part));
			for (int part = 0; part < blueprint.parts(); part++) {
				if (blueprint.open(part))
					continue;
				BlockPos at = blueprint.at(origin, part, facing);
				BlockState there = level.getBlockState(at);
				BlockState shaped = Block.updateFromNeighbourShapes(there, level, at);
				if (shaped != there)
					level.setBlockAndUpdate(at, shaped);
			}
			ponder.forEach(WorldSectionElement.class, WorldSectionElement::queueRedraw);
		});
	}

	/** The cells of a multiblock at {@code origin} on one layer, {@code y} up from its foot, but for {@code except}. */
	static Selection layer(SceneBuildingUtil util, Blueprint blueprint, BlockPos origin, Direction facing, int y,
		int... except) {
		Selection layer = null;
		outer:
		for (int part = 0; part < blueprint.parts(); part++) {
			if (blueprint.offset(part, facing).getY() != y)
				continue;
			for (int skip : except)
				if (skip == part)
					continue outer;
			Selection cell = util.select().position(blueprint.at(origin, part, facing));
			layer = layer == null ? cell : layer.add(cell);
		}
		if (layer == null)
			throw new IllegalArgumentException(blueprint.name() + " has nothing on layer " + y);
		return layer;
	}

	/** The last block is in: the whole turns into the formed multiblock, in a puff, as in the game. */
	static void form(SceneBuilder scene, Blueprint blueprint, BlockPos origin, Direction facing, Selection whole) {
		scene.world().restoreBlocks(whole);
		for (int part = 0; part < blueprint.parts(); part++) {
			if (blueprint.open(part))
				continue;
			Vec3 at = Vec3.atCenterOf(blueprint.at(origin, part, facing));
			scene.effects().emitParticles(at,
				scene.effects().particleEmitterWithinBlockSpace(ParticleTypes.CLOUD, new Vec3(0, .02, 0)), 1, 1);
		}
	}
}
