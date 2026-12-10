package com.mcremix.ponder;

import com.mcremix.earths.SacrificialAnodeBlock;
import com.mcremix.fluids.Patina;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;

import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Ponder scene for the Sacrificial Anode (0.122.0, card 29's pick): two runs of iron pipe across a pond, a magnesium
 * anode bolted on the north one. The south run rusts while the north one stays bright, the anode wearing through its
 * looks in its place, until it is gone and the north run rusts too. Ponder's world doesn't weather, so the scene sets
 * each step of rust and wear itself. The schematic is gen_earths.py's anode/intro.
 */
public class AnodeScenes {
	public static void intro(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("anode", "Keeping iron bright with a Sacrificial Anode");
		scene.configureBasePlate(0, 0, 5);
		Scenery.showPlate(scene, util, "anode/intro");
		scene.idle(5);

		Selection north = util.select().fromTo(0, 1, 1, 4, 1, 1);
		Selection south = util.select().fromTo(0, 1, 3, 4, 1, 3);
		// only the pipes over the water get wet
		Selection northWet = util.select().fromTo(1, 1, 1, 3, 1, 1);
		Selection southWet = util.select().fromTo(1, 1, 3, 3, 1, 3);
		BlockPos anodePos = util.grid().at(2, 2, 1);
		Selection anode = util.select().position(anodePos);

		scene.world().showSection(north, Direction.DOWN);
		scene.idle(5);
		scene.world().showSection(south, Direction.DOWN);
		scene.idle(20);
		scene.overlay().showText(80)
			.attachKeyFrame()
			.text("Wet iron and steel rust: pipes, tanks, machines and their casings alike")
			.pointAt(util.vector().topOf(util.grid().at(2, 1, 3)))
			.placeNearTarget();
		scene.idle(90);

		scene.world().showSection(anode, Direction.DOWN);
		scene.idle(15);
		scene.overlay().showText(100)
			.attachKeyFrame()
			.text("A Sacrificial Anode of magnesium or zinc, bolted to iron or steel, corrodes in the iron's place")
			.pointAt(util.vector().topOf(anodePos))
			.placeNearTarget();
		scene.idle(110);

		// the south run rusts a stage while the north one stays bright, and the anode wears a look
		rust(scene, southWet, Patina.EXPOSED);
		wear(scene, anodePos, 1);
		scene.idle(20);
		scene.overlay().chaseBoundingBoxOutline(PonderPalette.GREEN, north, new AABB(util.grid().at(0, 1, 1))
			.expandTowards(4, 0, 0), 110);
		scene.overlay().showText(110)
			.attachKeyFrame()
			.colored(PonderPalette.GREEN)
			.text("Everything joined to it through iron and steel stays bright, out to 16 blocks along for magnesium and 8 for zinc")
			.pointAt(util.vector().topOf(util.grid().at(3, 1, 1)))
			.placeNearTarget();
		scene.idle(60);
		rust(scene, southWet, Patina.WEATHERED);
		scene.idle(60);
		scene.overlay().showText(70)
			.colored(PonderPalette.RED)
			.text("Iron it can't reach rusts as before")
			.pointAt(util.vector().topOf(util.grid().at(2, 1, 3)))
			.placeNearTarget();
		scene.idle(80);

		wear(scene, anodePos, 2);
		scene.idle(25);
		scene.overlay().showText(100)
			.attachKeyFrame()
			.text("It's eaten away instead, magnesium twice as fast as zinc. It works underwater too, as on a ship's hull")
			.pointAt(util.vector().topOf(anodePos))
			.placeNearTarget();
		scene.idle(50);
		wear(scene, anodePos, 3);
		rust(scene, southWet, Patina.OXIDIZED);
		scene.idle(60);

		scene.overlay().showControls(util.vector().topOf(anodePos), Pointing.DOWN, 60)
			.withItem(new ItemStack(com.simibubi.create.AllItems.GOGGLES.get()));
		scene.overlay().showText(80)
			.text("Goggles show how far one reaches, and how worn it is")
			.pointAt(util.vector().topOf(anodePos))
			.placeNearTarget();
		scene.idle(90);

		// eaten through, it's gone, and the north run starts to rust
		scene.world().hideSection(anode, Direction.UP);
		scene.effects().emitParticles(util.vector().centerOf(anodePos),
			scene.effects().simpleParticleEmitter(ParticleTypes.WHITE_ASH, new Vec3(0, .02, 0)), 8, 3);
		scene.idle(20);
		rust(scene, northWet, Patina.EXPOSED);
		scene.idle(10);
		scene.overlay().showText(90)
			.attachKeyFrame()
			.colored(PonderPalette.RED)
			.text("Once it's gone, the iron rusts again. Bolt on a new one before then")
			.pointAt(util.vector().topOf(util.grid().at(2, 1, 1)))
			.placeNearTarget();
		scene.idle(100);
		scene.markAsFinished();
	}

	private static void rust(CreateSceneBuilder scene, Selection pipes, Patina patina) {
		scene.world().modifyBlocks(pipes, state ->
			state.hasProperty(Patina.PROPERTY) ? state.setValue(Patina.PROPERTY, patina) : state, false);
	}

	private static void wear(CreateSceneBuilder scene, BlockPos anode, int wear) {
		scene.world().modifyBlock(anode, state -> state.hasProperty(SacrificialAnodeBlock.WEAR)
			? state.setValue(SacrificialAnodeBlock.WEAR, wear) : state, false);
	}
}
