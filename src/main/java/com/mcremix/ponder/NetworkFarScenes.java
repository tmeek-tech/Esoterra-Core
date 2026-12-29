package com.mcremix.ponder;

import static com.mcremix.ponder.EnergisticsScenes.stack;
import static com.mcremix.ponder.NetworkScenes.power;
import static com.mcremix.ponder.NetworkScenes.say;
import static com.mcremix.ponder.NetworkScenes.set;

import com.simibubi.create.foundation.ponder.CreateSceneBuilder;

import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.element.ElementLink;
import net.createmod.ponder.api.element.EntityElement;
import net.createmod.ponder.api.element.WorldSectionElement;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Ponder scenes for what a player builds once a network of Applied Energistics' has outgrown its room (0.166.0): matter
 * squeezed down, chunks kept loaded and rooms moved whole. The builds are tools/gen_energistics_ponder.py's.
 */
public class NetworkFarScenes {
	public static void condenser(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("matter_condenser", "Squeezing things to nothing");
		scene.configureBasePlate(0, 0, 5);
		Scenery.showPlate(scene, util, "energistics/condenser");
		scene.idle(5);

		BlockPos condenser = util.grid().at(2, 1, 2), chute = condenser.above(), funnel = condenser.west();
		Vec3 front = util.vector().blockSurface(condenser, Direction.NORTH), above = util.vector().centerOf(chute.above());
		scene.world().showSection(util.select().fromTo(condenser, chute), Direction.DOWN);
		scene.idle(15);
		say(scene, 90)
			.text("A Matter Condenser squeezes whatever you give it down to nothing, items and fluids alike")
			.pointAt(front);
		for (ItemLike rubbish : new ItemLike[] { Items.COBBLESTONE, Items.ROTTEN_FLESH, Items.GRAVEL, Items.DIRT }) {
			drop(scene, above, new ItemStack(rubbish));
			scene.idle(12);
		}
		scene.idle(42);

		scene.overlay().showControls(front, Pointing.RIGHT, 40).rightClick().withItem(stack("cell_component_1k", 1));
		scene.idle(10);
		scene.world().showSection(util.select().position(funnel), Direction.EAST);
		scene.idle(10);
		say(scene, 110)
			.text("With a storage component in it, it saves up what it squeezes: 256 things make a Matter Ball, for paint balls and the Matter Cannon")
			.pointAt(front);
		for (int i = 0; i < 4; i++) {
			drop(scene, above, new ItemStack(Items.COBBLESTONE));
			scene.idle(12);
		}
		ElementLink<EntityElement> ball = scene.world().createItemEntity(util.vector().centerOf(funnel).add(-0.4, -0.1, 0),
			util.vector().of(-0.04, 0, 0), stack("matter_ball", 1));
		scene.world().flapFunnel(funnel, true);
		scene.idle(72);
		scene.world().modifyEntity(ball, Entity::discard);
		scene.overlay().showControls(front, Pointing.RIGHT, 90).rightClick().withItem(stack("cell_component_64k", 1));
		say(scene, 100)
			.colored(PonderPalette.GREEN)
			.text("A 64k component or bigger lets it make Singularities, at 256,000 things apiece. A Quantum Bridge takes one, so keep it fed")
			.pointAt(front);
		scene.idle(110);
		scene.markAsFinished();
	}

	/** Drops a thing into the chute from here, and takes it away once it is in. */
	private static void drop(CreateSceneBuilder scene, Vec3 from, ItemStack stack) {
		ElementLink<EntityElement> item = scene.world().createItemEntity(from, new Vec3(0, -0.1, 0), stack);
		scene.idle(8);
		scene.world().modifyEntity(item, Entity::discard);
	}

	/** A chunk's edge runs between x 4 and x 3: what lies past it goes dark until the anchor is there. */
	public static void anchor(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("spatial_anchor", "Keeping a network awake");
		scene.configureBasePlate(0, 0, 7);
		scene.scaleSceneView(0.8f);
		Scenery.showPlate(scene, util, "energistics/anchor");
		scene.idle(5);

		BlockPos anchor = util.grid().at(6, 1, 3), drive = anchor.west(), bus = util.grid().at(1, 1, 3);
		Selection far = util.select().fromTo(1, 1, 3, 3, 1, 3);
		AABB near = new AABB(4, 0.95, 0, 7, 1.05, 7), beyond = new AABB(0, 0.95, 0, 4, 1.05, 7);
		scene.world().modifyBlock(anchor, state -> set(state, "powered", "false"), false);
		scene.world().showSection(util.select().fromTo(4, 1, 3, 5, 1, 3), Direction.DOWN);
		scene.idle(5);
		scene.world().showSection(util.select().fromTo(0, 1, 3, 3, 1, 3), Direction.DOWN);
		scene.idle(15);
		scene.overlay().chaseBoundingBoxOutline(PonderPalette.GREEN, near, near, 110);
		scene.overlay().chaseBoundingBoxOutline(PonderPalette.RED, beyond, beyond, 110);
		power(scene, far, false);
		say(scene, 100)
			.colored(PonderPalette.RED)
			.text("A network runs only where the world is loaded. Walk away, and the far end of a long cable goes to sleep")
			.pointAt(util.vector().centerOf(bus));
		scene.idle(120);

		scene.world().showSection(util.select().position(anchor), Direction.WEST);
		scene.idle(15);
		scene.world().modifyBlock(anchor, state -> set(state, "powered", "true"), false);
		power(scene, far, true);
		scene.overlay().chaseBoundingBoxOutline(PonderPalette.GREEN, near, near, 100);
		scene.overlay().chaseBoundingBoxOutline(PonderPalette.GREEN, beyond, beyond, 100);
		say(scene, 100)
			.colored(PonderPalette.GREEN)
			.text("A Spatial Anchor keeps every chunk its network reaches loaded, and everything else in those chunks with it")
			.pointAt(util.vector().blockSurface(anchor, Direction.NORTH));
		scene.idle(110);
		say(scene, 90)
			.text("It draws 81 AE a tick for the first chunk, and each one more costs a little more than the last")
			.pointAt(util.vector().blockSurface(anchor, Direction.NORTH));
		scene.idle(100);
		say(scene, 90)
			.text("It can't hold on to another world. A Quantum Bridge to the moon wants an anchor at both ends")
			.pointAt(util.vector().blockSurface(anchor, Direction.NORTH));
		scene.idle(100);
		scene.markAsFinished();
	}

	/** A room marked out by its pylons, folded into a cell and out again. */
	public static void spatial(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("spatial_io", "Moving a whole room");
		scene.configureBasePlate(0, 0, 7);
		scene.scaleSceneView(0.75f);
		scene.setSceneOffsetY(-0.6f);
		Scenery.showPlate(scene, util, "energistics/spatial");
		scene.idle(5);

		BlockPos port = util.grid().at(5, 1, 0), lever = port.west();
		Selection room = util.select().fromTo(2, 1, 2, 4, 3, 4);
		AABB outline = new AABB(2, 1, 2, 5, 4, 5);
		Vec3 front = util.vector().blockSurface(port, Direction.NORTH), middle = util.vector().centerOf(3, 2, 3);
		scene.world().showSection(util.select().fromTo(5, 1, 5, 5, 4, 5), Direction.DOWN);
		scene.idle(15);
		scene.overlay().chaseBoundingBoxOutline(PonderPalette.BLUE, outline, outline, 120);
		say(scene, 110)
			.text("Spatial Pylons mark out a room from just outside it. Lay lines of two or more along its edges, one at least each way, and join them up with cable")
			.pointAt(util.vector().centerOf(5, 3, 5));
		scene.idle(120);

		ElementLink<WorldSectionElement> inside = scene.world().showIndependentSection(room, Direction.DOWN);
		scene.idle(10);
		scene.world().showSection(util.select().fromTo(lever, port), Direction.DOWN);
		scene.idle(15);
		scene.overlay().showControls(front, Pointing.RIGHT, 50).rightClick().withItem(stack("spatial_storage_cell_16", 1));
		say(scene, 110)
			.text("Put a big enough spatial cell in a Spatial IO Port. It saves up the power by itself, and wants more of it for fewer pylons")
			.pointAt(front);
		scene.idle(120);

		scene.world().modifyBlock(lever, state -> state.setValue(LeverBlock.POWERED, true), false);
		scene.effects().indicateRedstone(lever);
		scene.idle(5);
		scene.overlay().chaseBoundingBoxOutline(PonderPalette.WHITE, outline, outline, 15);
		scene.world().hideIndependentSection(inside, Direction.UP);
		scene.idle(15);
		say(scene, 100)
			.text("A redstone signal folds all of it into the cell: blocks, what's in them, and you, if you're standing there. So step out first")
			.pointAt(middle);
		scene.idle(110);
		scene.world().modifyBlock(lever, state -> state.setValue(LeverBlock.POWERED, false), false);
		scene.idle(10);
		scene.world().modifyBlock(lever, state -> state.setValue(LeverBlock.POWERED, true), false);
		scene.effects().indicateRedstone(lever);
		scene.idle(5);
		scene.overlay().chaseBoundingBoxOutline(PonderPalette.WHITE, outline, outline, 15);
		scene.world().showIndependentSection(room, Direction.DOWN);
		scene.idle(15);
		say(scene, 110)
			.colored(PonderPalette.GREEN)
			.text("The next signal puts it back, here or in any room of the same measurements. It's the only way to move Flawless Budding Quartz")
			.pointAt(middle);
		scene.idle(120);
		scene.markAsFinished();
	}
}
