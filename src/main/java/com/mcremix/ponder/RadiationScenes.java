package com.mcremix.ponder;

import com.mcremix.registry.ModUranium;
import com.mcremix.uranium.RadiationCounterBlock;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;

import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.RedstoneLampBlock;

/**
 * Ponder scene for the Radiation Counter (0.131.0, cards 91, 92 and 94): a counter on the plate reading a radium bead
 * set on a depot three blocks off, its needle swinging up and a lamp beside it lit by its signal; a block of lead set
 * between them, and the needle falling back; the bead put away in a Lead Pig. The schematic is tools/gen_uranium.py's
 * radiation_counter/intro. A Ponder level reads no radiation, so the scene moves the needle itself, to the readings the
 * real counter would give there: the bead three blocks off gives it 10, behind the lead 3, and in the pig nearly
 * nothing, 3 again by the pig's corner.
 */
public class RadiationScenes {
	public static void intro(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("radiation_counter", "Reading radiation");
		scene.configureBasePlate(0, 0, 5);
		// the lantern on its post stood above the top of the screen at full size
		scene.scaleSceneView(0.85f);
		Scenery.showPlate(scene, util, "radiation_counter/intro");
		scene.idle(5);

		BlockPos counter = util.grid().at(2, 1, 1), lamp = util.grid().at(3, 1, 1), depot = util.grid().at(2, 1, 4);
		BlockPos lead = util.grid().at(2, 1, 3), pig = util.grid().at(0, 1, 3);
		scene.world().showSection(util.select().position(counter), Direction.DOWN);
		scene.idle(15);
		scene.overlay().showText(100)
			.attachKeyFrame()
			.text("A Radiation Counter clicks faster the more radiation there is, and its needle swings to match")
			.pointAt(util.vector().blockSurface(counter, Direction.NORTH))
			.placeNearTarget();
		scene.idle(110);
		scene.overlay().showText(90)
			.text("Carried in the hotbar or the off hand, it reads where you stand")
			.pointAt(util.vector().topOf(counter))
			.placeNearTarget();
		scene.idle(100);

		scene.world().showSection(util.select().position(depot), Direction.DOWN);
		scene.idle(10);
		scene.world().createItemOnBeltLike(depot, Direction.UP, ModUranium.RADIUM_BEAD.asStack());
		scene.idle(10);
		needle(scene, counter, 0, 10);
		scene.overlay().showText(100)
			.attachKeyFrame()
			.colored(PonderPalette.GREEN)
			.text("Radium is strongly radioactive. Radiation falls off fast with distance: twice as far, a quarter as much")
			.pointAt(util.vector().topOf(depot))
			.placeNearTarget();
		scene.idle(110);

		scene.world().showSection(util.select().position(lamp), Direction.DOWN);
		scene.idle(10);
		scene.world().modifyBlock(lamp, s -> s.setValue(RedstoneLampBlock.LIT, true), false);
		scene.effects().indicateRedstone(counter);
		scene.overlay().showText(100)
			.text("Set down, it reads once a second and gives its reading as a redstone signal out of every side, 0 to 15")
			.pointAt(util.vector().blockSurface(lamp, Direction.NORTH))
			.placeNearTarget();
		scene.idle(110);

		scene.world().showSection(util.select().position(lead), Direction.DOWN);
		scene.idle(10);
		needle(scene, counter, 10, 3);
		scene.overlay().showText(110)
			.attachKeyFrame()
			.text("Every block between cuts it: lead to a fiftieth, water to a quarter, stone and metal by half, and the rest by a fifth")
			.pointAt(util.vector().topOf(lead))
			.placeNearTarget();
		scene.idle(120);

		scene.world().hideSection(util.select().position(lead), Direction.UP);
		scene.idle(10);
		needle(scene, counter, 3, 10);
		scene.world().showSection(util.select().position(pig), Direction.DOWN);
		scene.idle(15);
		scene.overlay().showControls(util.vector().topOf(pig), Pointing.DOWN, 40).rightClick()
			.withItem(ModUranium.RADIUM_BEAD.asStack());
		scene.idle(10);
		scene.world().removeItemsFromBelt(depot);
		needle(scene, counter, 10, 3);
		scene.overlay().showText(110)
			.attachKeyFrame()
			.text("A Lead Pig holds a stack and lets out a hundredth of its radiation, standing or carried. Broken, it comes away whole with what it holds")
			.pointAt(util.vector().topOf(pig))
			.placeNearTarget();
		scene.idle(120);

		scene.overlay().showText(120)
			.attachKeyFrame()
			.colored(PonderPalette.RED)
			.text("Radiation builds up in whoever is near, as a haze over their sight, settling by half every minute and a half. Once full, it hurts through any armour")
			.pointAt(util.vector().blockSurface(counter, Direction.NORTH))
			.placeNearTarget();
		scene.idle(130);
		scene.overlay().showText(100)
			.colored(PonderPalette.RED)
			.text("Past about 770 clicks a second, where the dial turns red, it fills whoever stays")
			.pointAt(util.vector().blockSurface(counter, Direction.NORTH))
			.placeNearTarget();
		scene.idle(110);
		scene.markAsFinished();
	}

	/** Swings a counter's needle from one reading to another, a reading every two ticks. */
	private static void needle(CreateSceneBuilder scene, BlockPos counter, int from, int to) {
		int step = to > from ? 1 : -1;
		for (int r = from + step; step > 0 ? r <= to : r >= to; r += step) {
			int reading = r;
			scene.world().modifyBlock(counter, s -> s.setValue(RadiationCounterBlock.READING, reading), false);
			scene.idle(2);
		}
	}
}
