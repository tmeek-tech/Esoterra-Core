package com.mcremix.ponder;

import org.patryk3211.powergrid.ponder.base.PowerGridSceneBuilder;

import com.mcremix.superconductor.CableTerminationBlock;
import com.simibubi.create.AllItems;

import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.DyeColor;

/**
 * Ponder scene for superconducting cable (0.130.0, cards 82 to 84): a run of cable between two Cable Terminations, a
 * voltage source wired to one and an electric motor to the other; liquid nitrogen pumped into the near one, which
 * frosts both over as the cable goes cold and makes the two one point of the circuit, so the far motor runs; and the
 * cable quenching once the nitrogen runs out. The schematic is tools/gen_rare_earth_uses.py's
 * superconducting_cable/intro. A Ponder level runs no cable, so the scene frosts the terminations and turns the motor
 * itself.
 */
public class SuperconductorScenes {
	public static void intro(SceneBuilder builder, SceneBuildingUtil util) {
		PowerGridSceneBuilder scene = new PowerGridSceneBuilder(builder);
		scene.title("superconducting_cable", "Carrying power with no loss in superconducting cable");
		scene.configureBasePlate(0, 0, 7);
		scene.scaleSceneView(0.9f);
		Scenery.showPlate(scene, util, "superconducting_cable/intro");
		scene.idle(5);

		BlockPos near = util.grid().at(1, 1, 3), far = util.grid().at(5, 1, 3);
		scene.world().showSection(util.select().position(near).add(util.select().position(far)), Direction.DOWN);
		scene.idle(10);
		for (int x = 2; x <= 4; x++) {
			scene.world().showSection(util.select().position(x, 1, 3), Direction.DOWN);
			scene.idle(4);
		}
		scene.idle(10);
		scene.overlay().showText(100)
			.attachKeyFrame()
			.text("Superconducting Cable is laid like a pipe, joining any cable or Cable Termination beside it")
			.pointAt(util.vector().blockSurface(util.grid().at(3, 1, 3), Direction.NORTH))
			.placeNearTarget();
		scene.idle(110);

		BlockPos source = util.grid().at(1, 1, 1), motor = util.grid().at(5, 1, 1);
		scene.world().showSection(util.select().position(source).add(util.select().position(motor)), Direction.DOWN);
		scene.idle(10);
		scene.electric().connect(source, 0, near, 0, DyeColor.RED);
		scene.electric().connect(source, 1, near, 1, DyeColor.BLACK);
		scene.idle(5);
		scene.electric().connect(far, 0, motor, 0, DyeColor.RED);
		scene.electric().connect(far, 1, motor, 1, DyeColor.BLACK);
		scene.idle(10);
		scene.overlay().showText(90)
			.attachKeyFrame()
			.text("Wire each termination by its two bushings: positive west, negative east")
			.pointAt(util.vector().topOf(near))
			.placeNearTarget();
		scene.idle(100);

		Selection pump = util.select().fromTo(1, 1, 4, 1, 2, 5);
		scene.world().showSection(pump, Direction.NORTH);
		scene.idle(10);
		scene.world().setKineticSpeed(util.select().fromTo(1, 1, 4, 1, 2, 4).add(util.select().position(1, 2, 5)), 32);
		scene.overlay().showText(110)
			.attachKeyFrame()
			.text("Pipe liquid nitrogen into a termination on any side but its top. Aluminium, copper, brass and nickel take the cold: steel, iron and PVC crack")
			.pointAt(util.vector().blockSurface(util.grid().at(1, 1, 4), Direction.WEST))
			.placeNearTarget();
		scene.idle(120);

		cold(scene, near, true);
		scene.idle(15);
		cold(scene, far, true);
		scene.idle(10);
		scene.world().setKineticSpeed(util.select().position(motor), 64);
		scene.effects().rotationSpeedIndicator(motor);
		scene.overlay().showText(110)
			.attachKeyFrame()
			.colored(PonderPalette.GREEN)
			.text("Cold, the cable has no resistance at all: its terminations are the same two points of the circuit, with no limit to the current")
			.pointAt(util.vector().topOf(far))
			.placeNearTarget();
		scene.idle(120);

		scene.overlay().showText(100)
			.text("The nitrogen boils away keeping it cold: a millibucket a block of cable every 30 seconds, and one a second at each termination")
			.pointAt(util.vector().blockSurface(util.grid().at(3, 1, 3), Direction.NORTH))
			.placeNearTarget();
		scene.idle(110);

		scene.world().setKineticSpeed(util.select().fromTo(1, 1, 4, 1, 2, 4).add(util.select().position(1, 2, 5)), 0);
		scene.idle(10);
		cold(scene, near, false);
		cold(scene, far, false);
		scene.world().setKineticSpeed(util.select().position(motor), 0);
		scene.overlay().showText(100)
			.attachKeyFrame()
			.colored(PonderPalette.RED)
			.text("Let it run dry and the cable quenches: its terminations part until it is cold again")
			.pointAt(util.vector().topOf(near))
			.placeNearTarget();
		scene.idle(110);
		scene.overlay().showControls(util.vector().topOf(near), Pointing.DOWN, 60)
			.withItem(AllItems.GOGGLES.asStack());
		scene.overlay().showText(80)
			.text("Goggles on a termination show its nitrogen, and how many others it is one with")
			.pointAt(util.vector().topOf(near))
			.placeNearTarget();
		scene.idle(90);
		scene.markAsFinished();
	}

	/** Frosts a termination over, or thaws it. */
	private static void cold(PowerGridSceneBuilder scene, BlockPos termination, boolean cold) {
		scene.world().modifyBlock(termination, state -> state.setValue(CableTerminationBlock.COLD, cold), false);
	}
}
