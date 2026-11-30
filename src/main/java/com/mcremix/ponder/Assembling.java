package com.mcremix.ponder;

import com.mcremix.assembly.Blueprint;
import com.mcremix.assembly.SectionCoreBlock;

import net.createmod.ponder.api.element.WorldSectionElement;
import net.createmod.ponder.api.level.PonderLevel;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Multiblocks built a block at a time, in Ponder (0.63.0): a scene's schematic holds the formed multiblock, so the
 * scene first lays its core and shell in its place, out of sight, shows them going in a few at a time, and puts the
 * formed blocks back once the last is in, as the game does.
 */
final class Assembling {
	private Assembling() {}

	/**
	 * Lays a multiblock's core and shell in place of the formed one round {@code core}, its open cells cleared, out of
	 * sight until shown; pipes and girders join up with each other as they would for a player.
	 */
	static void unform(SceneBuilder scene, Blueprint blueprint, BlockPos core, Direction facing) {
		scene.addInstruction(ponder -> {
			PonderLevel level = ponder.getWorld();
			for (int part = 0; part < blueprint.parts(); part++)
				level.setBlockAndUpdate(blueprint.at(core, part, facing), state(blueprint, part, facing));
			for (int part = 0; part < blueprint.parts(); part++) {
				if (blueprint.shell(part) == null)
					continue;
				BlockPos at = blueprint.at(core, part, facing);
				BlockState there = level.getBlockState(at);
				BlockState shaped = Block.updateFromNeighbourShapes(there, level, at);
				if (shaped != there)
					level.setBlockAndUpdate(at, shaped);
			}
			ponder.forEach(WorldSectionElement.class, WorldSectionElement::queueRedraw);
		});
	}

	/** What goes in a part's cell: the core its item sets down, a shell block, or nothing. */
	private static BlockState state(Blueprint blueprint, int part, Direction facing) {
		if (part == blueprint.core())
			return blueprint.coreBlock().defaultBlockState().setValue(SectionCoreBlock.FACING, facing);
		Block shell = blueprint.shell(part);
		return shell == null ? Blocks.AIR.defaultBlockState() : shell.defaultBlockState();
	}

	/** The cells of a multiblock round {@code core} on one layer, {@code y} up from its foot, but for its core. */
	static Selection layer(SceneBuildingUtil util, Blueprint blueprint, BlockPos core, Direction facing, int y) {
		Selection layer = null;
		for (int part = 0; part < blueprint.parts(); part++) {
			if (part == blueprint.core() || blueprint.offset(part, facing).getY() != y)
				continue;
			Selection cell = util.select().position(blueprint.at(core, part, facing));
			layer = layer == null ? cell : layer.add(cell);
		}
		if (layer == null)
			throw new IllegalArgumentException(blueprint.name() + " has nothing but its core on layer " + y);
		return layer;
	}

	/** The last block is in: the whole turns into the formed multiblock, in a puff, as in the game. */
	static void form(SceneBuilder scene, Blueprint blueprint, BlockPos core, Direction facing, Selection whole) {
		scene.world().restoreBlocks(whole);
		for (int part = 0; part < blueprint.parts(); part++) {
			if (blueprint.open(part))
				continue;
			Vec3 at = Vec3.atCenterOf(blueprint.at(core, part, facing));
			scene.effects().emitParticles(at,
				scene.effects().particleEmitterWithinBlockSpace(ParticleTypes.CLOUD, new Vec3(0, .02, 0)), 1, 1);
		}
	}
}
