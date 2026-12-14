package com.mcremix.ponder;

import com.mcremix.heat.HeatLevel;
import com.mcremix.polonium.PoloniumHeaterBlock;
import com.mcremix.registry.ModPile;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;

import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;

/**
 * The Polonium Heater's Ponder scene (0.133.0, cards 125 to 127; its own class since 0.139.0, when the Radioisotope
 * Generator's scene went with it). polonium_heater/intro: a heater fed four polonium beads, warming a step with each of
 * the first three, a basin set on it, and its heat falling a step every 138 days. A Ponder level runs no clock, so the
 * scene sets each look itself. The schematic is tools/gen_pile_uses.py's.
 */
public class PoloniumHeaterScenes {
	public static void heater(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("polonium_heater", "Heat with no fuel: the Polonium Heater");
		scene.configureBasePlate(0, 0, 5);
		scene.scaleSceneView(1.2f);
		Scenery.showPlate(scene, util, "polonium_heater/intro");
		scene.idle(5);

		BlockPos heater = util.grid().at(2, 1, 2);
		BlockPos basin = heater.above();
		Vec3 side = util.vector().blockSurface(heater, Direction.WEST);
		scene.world().showSection(util.select().position(heater), Direction.DOWN);
		scene.idle(15);
		scene.overlay().showText(90)
			.attachKeyFrame()
			.text("A Polonium Heater gives off heat with no fuel and no power, from the polonium set into it")
			.pointAt(side)
			.placeNearTarget();
		scene.idle(100);

		// four beads in, the first three each warming it a step
		Vec3 top = util.vector().topOf(heater);
		HeatLevel[] fed = { HeatLevel.WARM, HeatLevel.HOT, HeatLevel.SEARING, HeatLevel.SEARING };
		scene.overlay().showText(110)
			.attachKeyFrame()
			.text("Each Polonium Bead adds heat: past half a bead's worth it's Warm, past one Hot, past two Searing. It holds four")
			.pointAt(top)
			.placeNearTarget();
		scene.idle(10);
		for (HeatLevel heat : fed) {
			scene.overlay().showControls(top, Pointing.DOWN, 15).rightClick().withItem(ModPile.POLONIUM_BEAD.asStack());
			scene.idle(10);
			heat(scene, heater, heat);
			scene.idle(15);
		}
		scene.idle(10);

		scene.world().showSection(util.select().position(basin), Direction.DOWN);
		scene.idle(15);
		scene.overlay().showText(90)
			.attachKeyFrame()
			.colored(PonderPalette.GREEN)
			.text("Whatever stands on it is heated as by a fire: a basin, a boiler or a Furnace")
			.pointAt(util.vector().blockSurface(basin, Direction.WEST))
			.placeNearTarget();
		scene.idle(100);

		// it fades: a step each half-life
		scene.overlay().showText(110)
			.attachKeyFrame()
			.colored(PonderPalette.RED)
			.text("Polonium halves every 138 days, so it fades: four fresh beads stay Searing for 138 days, then Hot, then Warm")
			.pointAt(side)
			.placeNearTarget();
		scene.idle(30);
		for (HeatLevel heat : new HeatLevel[] { HeatLevel.HOT, HeatLevel.WARM, HeatLevel.COLD }) {
			heat(scene, heater, heat);
			scene.idle(25);
		}
		scene.idle(15);
		scene.overlay().showText(90)
			.text("Top it up as it fades. Broken, it keeps its polonium, and Goggles say how long it has left")
			.pointAt(side)
			.placeNearTarget();
		scene.idle(100);
		scene.markAsFinished();
	}

	/** The heater's look at {@code heat}, as the server sets it from what it holds. */
	private static void heat(CreateSceneBuilder scene, BlockPos heater, HeatLevel heat) {
		scene.world().modifyBlock(heater, state -> state.setValue(PoloniumHeaterBlock.HEAT, heat), false);
	}
}
