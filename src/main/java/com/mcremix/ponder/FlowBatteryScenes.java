package com.mcremix.ponder;

import com.mcremix.flow.FlowCellBlock;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;

import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

/**
 * Ponder scene for the Flow Cell (0.125.0, cards 41 to 43): two tanks of vanadium electrolyte, a Flow Cell between
 * them that takes their electrolyte for its charge, its sight glasses turning from green and blue to violet and yellow
 * as it charges, and a second cell on the same tanks. Its schematic comes from tools/gen_refinery_uses.py. A Ponder
 * level is a client's, where the cells never look for their tanks: the scene sets their charge itself.
 */
public class FlowBatteryScenes {
	/** Ticks between one step of the sight glasses' colour and the next, as the cell charges. */
	private static final int STEP = 18;

	public static void intro(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("flow_cell", "Storing power in a vanadium flow battery");
		scene.configureBasePlate(0, 0, 5);
		scene.scaleSceneView(1.3f);
		Scenery.showPlate(scene, util, "flow_battery/intro");
		scene.idle(5);

		BlockPos cell = util.grid().at(2, 1, 2);
		BlockPos upper = cell.above();
		Selection tanks = util.select().fromTo(2, 1, 1, 2, 2, 1).add(util.select().fromTo(2, 1, 3, 2, 2, 3));

		scene.world().showSection(tanks, Direction.DOWN);
		scene.idle(15);
		scene.overlay().showText(70)
			.attachKeyFrame()
			.text("A flow battery keeps its charge in tanks: two of them, full of Vanadium Electrolyte")
			.pointAt(util.vector().blockSurface(util.grid().at(2, 2, 1), Direction.WEST))
			.placeNearTarget();
		scene.idle(80);

		scene.world().showSection(util.select().position(cell), Direction.DOWN);
		scene.idle(10);
		charge(scene, cell, 1);
		scene.idle(5);
		scene.overlay().showText(90)
			.attachKeyFrame()
			.text("A Flow Cell between them takes their electrolyte for its charge: 120 Wh a bucket on each side, so bigger tanks hold more")
			.pointAt(util.vector().blockSurface(cell, Direction.WEST))
			.placeNearTarget();
		scene.idle(100);

		scene.overlay().showText(100)
			.attachKeyFrame()
			.colored(PonderPalette.GREEN)
			.text("Wire its terminals as you would a Battery's. Charging, its sight glasses turn from green and blue to violet and yellow: vanadium changes colour with its charge")
			.pointAt(util.vector().of(2.1, 1.5, 2.5))
			.placeNearTarget();
		scene.idle(25);
		for (int charge = 2; charge <= 5; charge++) {
			charge(scene, cell, charge);
			scene.idle(STEP);
		}
		scene.idle(100 - 25 - 4 * STEP + 10);

		scene.world().showSection(util.select().position(upper), Direction.DOWN);
		scene.idle(10);
		charge(scene, upper, 5);
		scene.idle(5);
		scene.overlay().showText(90)
			.attachKeyFrame()
			.text("More cells on the same tanks give more power at once, from the same charge. Goggles on a cell show how much is left")
			.pointAt(util.vector().blockSurface(upper, Direction.WEST))
			.placeNearTarget();
		scene.idle(100);
		scene.markAsFinished();
	}

	/** Sets how charged a cell's sight glasses show it, 0 to 5. */
	private static void charge(CreateSceneBuilder scene, BlockPos cell, int charge) {
		scene.world().modifyBlock(cell, state -> state.setValue(FlowCellBlock.CHARGE, charge), false);
	}
}
