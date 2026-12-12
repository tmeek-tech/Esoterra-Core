package com.mcremix.ponder;

import com.mcremix.heat.HeatLevel;
import com.mcremix.registry.ModPile;
import com.mcremix.registry.ModPileUses;
import com.mcremix.rtg.PoloniumHeaterBlock;
import com.mcremix.rtg.RtgBlock;
import com.simibubi.create.AllItems;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;

import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;

/**
 * Ponder scenes for the graphite pile's uses (0.133.0, cards 118 to 127). radioisotope_generator/intro: a generator,
 * a heat source set into it by hand and its sight port lighting, what it gives and how radioactive it is, two blocks
 * set against its fins and what they cost, and a wrench taking the heat source out. polonium_heater/intro: a heater
 * fed four polonium beads, warming a step with each of the first three, a basin set on it, and its heat falling a step
 * every 138 days. A Ponder level runs no circuit and no clock, so the scenes set each look themselves. The schematics
 * are tools/gen_pile_uses.py's; the camera looks from the north-west, so the blocks against the fins stand behind.
 */
public class RtgScenes {
	public static void intro(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("radioisotope_generator", "Power with no fuel: the Radioisotope Generator");
		scene.configureBasePlate(0, 0, 5);
		scene.scaleSceneView(1.2f);
		Scenery.showPlate(scene, util, "radioisotope_generator/intro");
		scene.idle(5);

		BlockPos rtg = util.grid().at(2, 1, 2);
		Vec3 side = util.vector().blockSurface(rtg, Direction.WEST);
		scene.world().showSection(util.select().position(rtg), Direction.DOWN);
		scene.idle(15);
		scene.overlay().showText(90)
			.attachKeyFrame()
			.text("A Radioisotope Generator turns heat straight into power, with no fuel and no moving parts")
			.pointAt(side)
			.placeNearTarget();
		scene.idle(100);

		// the heat source, set in from the top by hand: the sight port lights
		Vec3 port = util.vector().topOf(rtg);
		scene.overlay().showControls(port, Pointing.DOWN, 40).rightClick()
			.withItem(ModPileUses.PLUTONIUM_238_HEAT_SOURCE.asStack());
		scene.idle(10);
		scene.world().modifyBlock(rtg, state -> state.setValue(RtgBlock.LOADED, true), false);
		scene.overlay().showText(90)
			.attachKeyFrame()
			.text("Set a Plutonium-238 Heat Source into it by hand. The sight port on top glows while one is in")
			.pointAt(port)
			.placeNearTarget();
		scene.idle(100);

		// its terminals: + to the west, - to the east, on its top ring
		Vec3 positive = util.vector().of(2.25, 1.97, 2.5);
		scene.overlay().showText(100)
			.attachKeyFrame()
			.colored(PonderPalette.GREEN)
			.text("Wire its terminals as you would a Battery's. It gives about 124 W, for good: plutonium-238 takes 88 years to halve")
			.pointAt(positive)
			.placeNearTarget();
		scene.idle(110);
		scene.overlay().showText(90)
			.text("It's mildly radioactive: standing beside it, your radiation builds to about a third")
			.pointAt(side)
			.placeNearTarget();
		scene.idle(100);

		// two blocks against its fins, behind it from here
		Selection blocks = util.select().position(2, 1, 3).add(util.select().position(3, 1, 2));
		scene.world().showSection(blocks, Direction.DOWN);
		scene.idle(15);
		scene.overlay().showText(100)
			.attachKeyFrame()
			.colored(PonderPalette.RED)
			.text("Its heat goes out through its fins. Each finned side against something solid costs a quarter of its power")
			.pointAt(util.vector().topOf(util.grid().at(2, 1, 3)))
			.placeNearTarget();
		scene.idle(110);
		scene.world().hideSection(blocks, Direction.UP);
		scene.idle(20);

		// a wrench takes the heat source out again
		scene.overlay().showControls(side, Pointing.LEFT, 40).rightClick().withItem(AllItems.WRENCH.asStack());
		scene.idle(10);
		scene.world().modifyBlock(rtg, state -> state.setValue(RtgBlock.LOADED, false), false);
		scene.overlay().showText(80)
			.attachKeyFrame()
			.text("A wrench takes the heat source out again")
			.pointAt(side)
			.placeNearTarget();
		scene.idle(90);
		scene.markAsFinished();
	}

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
