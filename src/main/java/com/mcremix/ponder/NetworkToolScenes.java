package com.mcremix.ponder;

import static com.mcremix.ponder.EnergisticsScenes.stack;
import static com.mcremix.ponder.NetworkScenes.say;

import com.simibubi.create.foundation.ponder.CreateSceneBuilder;

import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;

/** Ponder scenes for what a player of Applied Energistics carries about (0.166.0). The builds are tools/gen_energistics_ponder.py's. */
public class NetworkToolScenes {
	public static void painting(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("painting", "Painting cables and walls");
		scene.configureBasePlate(0, 0, 6);
		scene.scaleSceneView(0.9f);
		Scenery.showPlate(scene, util, "energistics/painting");
		scene.idle(5);

		Selection cable = util.select().fromTo(1, 1, 1, 4, 1, 1), wall = util.select().fromTo(1, 1, 4, 4, 3, 4);
		scene.world().showSection(cable, Direction.DOWN);
		scene.idle(15);
		String[] colours = { "malachite_green", "teal", "periwinkle", "orchid" };
		say(scene, 110)
			.text("A Color Applicator paints cable where it lies, and most things that come in colours besides. It has 32 of them, and a Snowball washes any off")
			.pointAt(util.vector().centerOf(2, 1, 1));
		for (int i = 0; i < colours.length; i++) {
			BlockPos at = util.grid().at(4 - i, 1, 1);
			scene.overlay().showControls(util.vector().topOf(at), Pointing.DOWN, 18).rightClick().withItem(stack("color_applicator", 1));
			scene.idle(8);
			paint(scene, util, at, colours[i] + "_covered_cable");
			scene.idle(14);
		}
		scene.idle(32);
		Vec3 middle = util.vector().centerOf(2, 1, 1);
		scene.overlay().showControls(util.vector().topOf(2, 1, 1), Pointing.DOWN, 90).withItem(stack("color_applicator", 1));
		say(scene, 100)
			.text("It's filled as a storage cell is: in an ME Chest, with dyes or paint balls. Sneak and scroll to change colour")
			.pointAt(middle);
		scene.idle(110);

		scene.world().showSection(wall, Direction.DOWN);
		scene.idle(15);
		scene.overlay().showControls(util.vector().of(2.5, 2.5, 2), Pointing.RIGHT, 90).rightClick()
			.withItem(stack("matter_cannon", 1));
		say(scene, 110)
			.colored(PonderPalette.GREEN)
			.text("Loaded in a Matter Cannon, paint balls burst on whatever they hit. Lumen Paint Balls go on glowing in the dark")
			.pointAt(util.vector().of(2.5, 2.5, 4));
		for (int[] at : new int[][] { { 4, 2 }, { 3, 3 }, { 3, 1 }, { 2, 2 } }) {
			scene.idle(12);
			scene.world().showSection(util.select().position(at[0], at[1], 3), Direction.SOUTH);
			scene.world().restoreBlocks(util.select().position(at[0], at[1], 3));
		}
		scene.idle(72);
		scene.overlay().showControls(util.vector().of(2.5, 2.5, 2), Pointing.RIGHT, 80).withItem(new ItemStack(Items.IRON_NUGGET));
		say(scene, 90)
			.text("Loaded with Matter Balls or metal nuggets it's a gun, and the heavier the metal, the harder it hits")
			.pointAt(util.vector().of(2.5, 2.5, 4));
		scene.idle(100);
		scene.markAsFinished();
	}

	/** Turns a cable into one of that kind, joined and lit as it was. */
	private static void paint(CreateSceneBuilder scene, SceneBuildingUtil util, BlockPos at, String kind) {
		scene.world().modifyBlockEntityNBT(util.select().position(at), BlockEntity.class, nbt -> {
			CompoundTag cable = nbt.getCompound("cable");
			cable.putString("id", "ae2:" + kind);
			nbt.put("cable", cable);
		}, true);
	}

	public static void tools(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("me_tools", "Tools for a network");
		scene.configureBasePlate(0, 0, 5);
		Scenery.showPlate(scene, util, "energistics/tools");
		scene.idle(5);

		BlockPos left = util.grid().at(3, 2, 3), right = util.grid().at(1, 2, 3), terminal = util.grid().at(2, 2, 3);
		BlockPos water = util.grid().at(3, 0, 1), stone = util.grid().at(2, 0, 1);
		Vec3 leftBus = util.vector().centerOf(left).add(0, -0.3, -0.2), rightBus = util.vector().centerOf(right).add(0, -0.3, -0.2);
		scene.world().showSection(util.select().fromTo(1, 1, 3, 3, 1, 3), Direction.DOWN);
		scene.idle(5);
		scene.world().showSection(util.select().fromTo(1, 2, 3, 3, 2, 3), Direction.DOWN);
		scene.idle(15);
		scene.overlay().showControls(util.vector().topOf(terminal), Pointing.DOWN, 90).rightClick().whileSneaking()
			.withItem(stack("certus_quartz_wrench", 1));
		say(scene, 100)
			.text("A wrench turns a network's machines and, if you sneak, takes them up whole. Create's own does it just as well")
			.pointAt(util.vector().blockSurface(terminal, Direction.NORTH));
		scene.idle(110);
		scene.overlay().showControls(util.vector().topOf(terminal), Pointing.DOWN, 100).rightClick()
			.withItem(stack("network_tool", 1));
		say(scene, 110)
			.text("A Network Tool lists everything on the network you use it on, and what it draws. Nine cards kept in it are at hand in every machine")
			.pointAt(util.vector().blockSurface(terminal, Direction.NORTH));
		scene.idle(120);

		scene.overlay().showControls(leftBus, Pointing.RIGHT, 45).rightClick().whileSneaking().withItem(stack("memory_card", 1));
		say(scene, 110)
			.text("A Memory Card copies one machine's settings to others like it: sneak and use it on the first, then use it on the rest")
			.pointAt(leftBus);
		scene.idle(55);
		scene.overlay().showControls(rightBus, Pointing.RIGHT, 45).rightClick().withItem(stack("memory_card", 1));
		scene.effects().indicateSuccess(right);
		scene.idle(65);

		scene.overlay().showControls(util.vector().topOf(water), Pointing.DOWN, 45).rightClick().whileSneaking()
			.withItem(stack("entropy_manipulator", 1));
		say(scene, 110)
			.colored(PonderPalette.GREEN)
			.text("An Entropy Manipulator heats what you use it on, and chills it if you sneak. Water freezes, and cobblestone melts back into stone")
			.pointAt(util.vector().topOf(stone));
		scene.idle(20);
		scene.world().setBlock(water, Blocks.ICE.defaultBlockState(), true);
		scene.idle(35);
		scene.overlay().showControls(util.vector().topOf(stone), Pointing.DOWN, 45).rightClick()
			.withItem(stack("entropy_manipulator", 1));
		scene.idle(20);
		scene.world().setBlock(stone, Blocks.STONE.defaultBlockState(), true);
		scene.idle(45);
		scene.markAsFinished();
	}
}
