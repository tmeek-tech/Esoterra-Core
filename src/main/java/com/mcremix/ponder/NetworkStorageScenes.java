package com.mcremix.ponder;

import static com.mcremix.ponder.EnergisticsScenes.stack;
import static com.mcremix.ponder.NetworkScenes.look;
import static com.mcremix.ponder.NetworkScenes.say;
import static com.mcremix.ponder.NetworkScenes.set;

import com.simibubi.create.foundation.ponder.CreateSceneBuilder;

import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/**
 * Ponder scenes for what a network of Applied Energistics' keeps and where, and the screens that show it (0.166.0). The builds
 * are tools/gen_energistics_ponder.py's.
 */
public class NetworkStorageScenes {
	public static void cells(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("storage_cells", "What a storage cell holds");
		scene.configureBasePlate(0, 0, 5);
		Scenery.showPlate(scene, util, "energistics/cells");
		scene.idle(5);

		BlockPos drive = util.grid().at(4, 1, 3), chest = util.grid().at(2, 1, 3), bench = util.grid().at(2, 1, 1);
		Vec3 front = util.vector().blockSurface(chest, Direction.NORTH), lights = util.vector().blockSurface(drive, Direction.NORTH);
		Vec3 onBench = util.vector().topOf(bench);
		scene.world().showSection(util.select().fromTo(2, 1, 3, 4, 1, 3), Direction.DOWN);
		scene.idle(15);
		say(scene, 110)
			.text("A cell's light tells how it's doing: green when empty, blue with room to spare, orange when it takes no new kinds and red when it's full")
			.pointAt(lights);
		scene.idle(120);
		say(scene, 110)
			.text("Eight things fit in a byte, but each kind takes a slice of the cell before that. Keep all 63 and half of it has gone on labels")
			.pointAt(lights);
		scene.idle(120);

		scene.overlay().showControls(front, Pointing.RIGHT, 40).rightClick().withItem(stack("item_storage_cell_4k", 1));
		scene.idle(15);
		look(scene, util.select().position(chest), visual -> {
			visual.putString("cellStatus", "NOT_EMPTY");
			visual.putString("cellId", "ae2:item_storage_cell_4k");
		});
		say(scene, 90)
			.text("An ME Chest takes one cell. The screen on top opens that cell and no other, which is the way to see what's in it")
			.pointAt(front);
		scene.idle(100);

		scene.world().showSection(util.select().position(bench), Direction.DOWN);
		scene.idle(15);
		scene.overlay().showControls(onBench, Pointing.DOWN, 85).withItem(stack("inverter_card", 1));
		say(scene, 90)
			.text("At a Cell Workbench you list what a cell may take. An Inverter Card turns that round, to all but the list")
			.pointAt(util.vector().blockSurface(bench, Direction.WEST));
		scene.idle(100);
		scene.overlay().showControls(onBench, Pointing.DOWN, 55).withItem(stack("equal_distribution_card", 1));
		say(scene, 120)
			.text("An Equal Distribution Card keeps each kind an equal share, so cobblestone can't crowd out the rest. An Overflow Destruction Card destroys what won't fit")
			.pointAt(util.vector().blockSurface(bench, Direction.WEST));
		scene.idle(60);
		scene.overlay().showControls(onBench, Pointing.DOWN, 55).withItem(stack("void_card", 1));
		scene.idle(70);
		scene.overlay().showControls(lights, Pointing.RIGHT, 80).withItem(stack("item_storage_cell_4k", 1));
		say(scene, 100)
			.colored(PonderPalette.GREEN)
			.text("What's in a cell stays in it when you take it out. Sneak and use an empty one to get its parts back")
			.pointAt(lights);
		scene.idle(110);
		scene.markAsFinished();
	}

	public static void sorting(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("storage_priority", "Where things end up");
		scene.configureBasePlate(0, 0, 5);
		Scenery.showPlate(scene, util, "energistics/sorting");
		scene.idle(5);

		BlockPos drive = util.grid().at(4, 1, 2), port = util.grid().at(3, 1, 2), vault = util.grid().at(1, 1, 2);
		scene.world().showSection(util.select().position(drive).add(util.select().position(vault)), Direction.DOWN);
		scene.idle(5);
		scene.world().showSection(util.select().fromTo(1, 2, 2, 4, 2, 2), Direction.DOWN);
		scene.idle(15);
		say(scene, 100)
			.text("Every drive, chest and Storage Bus has a priority. Things go to the highest that will take them, and come out of the lowest")
			.pointAt(util.vector().centerOf(2, 2, 2));
		scene.idle(110);
		scene.overlay().showControls(util.vector().topOf(1, 2, 2), Pointing.DOWN, 90).rightClick()
			.withItem(new ItemStack(Items.COBBLESTONE));
		say(scene, 100)
			.colored(PonderPalette.GREEN)
			.text("Set the vault's bus to cobblestone and put its priority up, and all of it lands there. The cells stay free for the rest")
			.pointAt(util.vector().blockSurface(vault, Direction.NORTH));
		scene.idle(110);
		say(scene, 80)
			.text("Between two the same, a thing goes where there's some of it already")
			.pointAt(util.vector().blockSurface(drive, Direction.NORTH));
		scene.idle(90);

		scene.world().showSection(util.select().position(port), Direction.SOUTH);
		scene.idle(15);
		scene.overlay().showControls(util.vector().blockSurface(port, Direction.NORTH), Pointing.RIGHT, 80).rightClick()
			.withItem(stack("item_storage_cell_1k", 1));
		say(scene, 110)
			.text("An ME IO Port empties cells into the network, or fills them from it, six at a time. It's the quick way to move into bigger ones")
			.pointAt(util.vector().blockSurface(port, Direction.NORTH));
		scene.idle(120);
		scene.markAsFinished();
	}

	/** A wall of every screen there is, a column at a time. */
	public static void terminals(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("me_terminals", "A screen for every job");
		scene.configureBasePlate(0, 0, 6);
		scene.scaleSceneView(0.9f);
		scene.setSceneOffsetY(-0.8f);
		Scenery.showPlate(scene, util, "energistics/terminals");
		scene.idle(5);

		Selection top = util.select().fromTo(1, 3, 4, 4, 3, 4), middle = util.select().fromTo(1, 2, 4, 4, 2, 5);
		Selection bottom = util.select().fromTo(1, 1, 4, 4, 1, 4);
		scene.world().showSection(bottom, Direction.DOWN);
		scene.idle(4);
		scene.world().showSection(middle, Direction.DOWN);
		scene.idle(4);
		scene.world().showSection(top, Direction.DOWN);
		scene.idle(15);
		say(scene, 110)
			.text("A Terminal lists what's stored. A Crafting Terminal has a crafting grid as well, and fills it up again from storage")
			.pointAt(screen(util, 3, 3));
		scene.idle(120);
		say(scene, 100)
			.text("A Pattern Access Terminal opens every Pattern Provider on the network, so nobody has to walk round them")
			.pointAt(screen(util, 2, 3));
		scene.idle(110);
		say(scene, 110)
			.text("A Storage Monitor counts one thing. A Conversion Monitor hands it over as well: hit it for a stack, use it to put some back")
			.pointAt(screen(util, 1, 3));
		scene.idle(120);
		scene.overlay().showControls(util.vector().topOf(4, 3, 4), Pointing.DOWN, 90).rightClick().withItem(stack("view_cell", 1));
		say(scene, 100)
			.text("A View Cell in a terminal's side narrows what it lists. A Cell Workbench sets what it lets through")
			.pointAt(screen(util, 4, 3));
		scene.idle(110);
		say(scene, 100)
			.colored(PonderPalette.GREEN)
			.text("Every screen takes the colour of its cable. Illuminated Panels show nothing, and are there for the light")
			.pointAt(screen(util, 2, 1));
		scene.idle(110);
		scene.markAsFinished();
	}

	/** The face of the screen on the wall at that column and height. */
	private static Vec3 screen(SceneBuildingUtil util, int x, int y) {
		return util.vector().blockSurface(util.grid().at(x, y, 4), Direction.NORTH);
	}

	public static void wireless(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("me_wireless", "A terminal in your pocket");
		scene.configureBasePlate(0, 0, 5);
		Scenery.showPlate(scene, util, "energistics/wireless");
		scene.idle(5);

		BlockPos point = util.grid().at(2, 2, 3), charger = util.grid().at(1, 1, 1);
		Vec3 top = util.vector().topOf(point), slot = util.vector().blockSurface(charger, Direction.WEST);
		scene.world().showSection(util.select().fromTo(2, 1, 3, 3, 1, 3), Direction.DOWN);
		scene.idle(5);
		scene.world().showSection(util.select().position(point), Direction.DOWN);
		scene.idle(10);
		scene.world().modifyBlock(point, state -> set(state, "state", "has_channel"), false);
		scene.idle(5);
		say(scene, 90)
			.text("A Wireless Access Point opens its network to every wireless terminal within 16 blocks")
			.pointAt(util.vector().centerOf(point));
		scene.idle(100);
		scene.overlay().showControls(top, Pointing.DOWN, 70).rightClick().withItem(stack("wireless_booster", 1));
		say(scene, 80)
			.text("Wireless Boosters in it reach further. A stack of them covers more than 500 blocks")
			.pointAt(util.vector().centerOf(point));
		scene.idle(90);
		scene.overlay().showControls(top, Pointing.DOWN, 70).rightClick().withItem(stack("wireless_crafting_terminal", 1));
		say(scene, 80)
			.text("Put a terminal in the access point once to pair the two. After that it works from your hand")
			.pointAt(util.vector().centerOf(point));
		scene.idle(90);

		scene.world().showSection(util.select().position(charger), Direction.DOWN);
		scene.idle(15);
		scene.overlay().showControls(util.vector().blockSurface(charger, Direction.NORTH), Pointing.RIGHT, 70).rightClick()
			.withItem(stack("wireless_crafting_terminal", 1));
		scene.idle(5);
		EnergisticsScenes.holds(scene, util, charger, stack("wireless_crafting_terminal", 1));
		say(scene, 80)
			.text("It runs down as you use it. A Charger fills it again, and Energy Cards make it last")
			.pointAt(slot);
		scene.idle(90);
		scene.overlay().showControls(util.vector().topOf(charger), Pointing.DOWN, 90).withItem(stack("portable_item_cell_1k", 1));
		say(scene, 100)
			.text("A Portable Cell is a storage cell with a screen of its own. It needs charging too, but no network")
			.pointAt(slot);
		scene.idle(110);
		say(scene, 100)
			.colored(PonderPalette.GREEN)
			.text("Its reach stops at the edge of the world. To use one on the moon, put an access point at that end of a Quantum Bridge too")
			.pointAt(util.vector().centerOf(point));
		scene.idle(110);
		scene.markAsFinished();
	}
}
