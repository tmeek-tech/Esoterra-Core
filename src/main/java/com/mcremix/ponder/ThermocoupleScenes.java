package com.mcremix.ponder;

import com.mcremix.heat.HeatLevel;
import com.mcremix.platinum.ThermocoupleBlock;
import com.mcremix.platinum.Thermocouples;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;

import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.RedStoneWireBlock;
import net.minecraft.world.level.block.RedstoneLampBlock;

/**
 * Ponder scene for the Thermocouple (0.126.0, card 50's pick): one bolted to a Furnace's wall, redstone from it to a
 * lamp, the Furnace heating from cold to Searing and the signal rising with it, 1 for every 100 C. A Ponder level is a
 * client's, where the thermocouple never reads anything: the scene sets the Furnace's heat and the signal itself. The
 * schematic is tools/gen_platinum.py's thermocouple/intro.
 */
public class ThermocoupleScenes {
	public static void intro(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("thermocouple", "Reading heat with a Thermocouple");
		scene.configureBasePlate(0, 0, 5);
		scene.scaleSceneView(1.25f);
		Scenery.showPlate(scene, util, "thermocouple/intro");
		scene.idle(5);

		BlockPos furnace = util.grid().at(2, 1, 2);
		BlockPos thermocouple = util.grid().at(2, 1, 1);
		BlockPos wire = util.grid().at(1, 1, 1);
		BlockPos lamp = util.grid().at(0, 1, 1);

		scene.world().showSection(util.select().fromTo(2, 1, 2, 2, 2, 2), Direction.DOWN);
		scene.idle(15);
		scene.world().showSection(util.select().position(thermocouple), Direction.SOUTH);
		scene.idle(10);
		scene.overlay().showText(80)
			.attachKeyFrame()
			.text("A Thermocouple turns heat into a redstone signal. Bolt it to anything hot, as you would a lever")
			.pointAt(util.vector().blockSurface(thermocouple, Direction.NORTH))
			.placeNearTarget();
		scene.idle(90);

		scene.world().showSection(util.select().fromTo(0, 1, 1, 1, 1, 1), Direction.EAST);
		scene.idle(15);
		heat(scene, util, furnace, thermocouple, wire, lamp, HeatLevel.WARM);
		scene.idle(10);
		scene.overlay().showText(100)
			.attachKeyFrame()
			.text("It gives 1 for every 100 °C of what it touches. A Warm fire is about 250 °C: a signal of 2")
			.pointAt(util.vector().blockSurface(thermocouple, Direction.WEST))
			.placeNearTarget();
		scene.idle(110);

		heat(scene, util, furnace, thermocouple, wire, lamp, HeatLevel.HOT);
		scene.idle(30);
		heat(scene, util, furnace, thermocouple, wire, lamp, HeatLevel.SEARING);
		scene.idle(10);
		scene.overlay().showText(100)
			.colored(PonderPalette.RED)
			.text("Hot reads 700 °C, a 7; Searing 1200 °C, a 12. At 1500 °C or more it gives a full 15")
			.pointAt(util.vector().blockSurface(wire, Direction.UP))
			.placeNearTarget();
		scene.idle(110);

		scene.overlay().showText(110)
			.attachKeyFrame()
			.text("On a tank or a pipe it reads the fluid inside. Power Grid's heaters and parts it reads by their own temperature")
			.pointAt(util.vector().blockSurface(thermocouple, Direction.NORTH))
			.placeNearTarget();
		scene.idle(120);

		heat(scene, util, furnace, thermocouple, wire, lamp, HeatLevel.COLD);
		scene.idle(10);
		scene.overlay().showText(100)
			.attachKeyFrame()
			.colored(PonderPalette.GREEN)
			.text("When the fire dies, so does the signal: just the thing to stop a pump before something cools too far")
			.pointAt(util.vector().blockSurface(lamp, Direction.UP))
			.placeNearTarget();
		scene.idle(110);
		scene.markAsFinished();
	}

	/** The Furnace burning at {@code heat}, and the thermocouple's signal and the redstone from it as that would set. */
	private static void heat(CreateSceneBuilder scene, SceneBuildingUtil util, BlockPos furnace, BlockPos thermocouple,
		BlockPos wire, BlockPos lamp, HeatLevel heat) {
		boolean lit = heat != HeatLevel.COLD;
		HeatScenes.setKiln(scene, util, furnace, new ItemStack[] { ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY,
			ItemStack.EMPTY }, lit ? new ItemStack(Items.COAL, 8) : ItemStack.EMPTY, ItemStack.EMPTY, heat, false);
		int signal = Thermocouples.signal(Thermocouples.celsius(heat));
		scene.world().modifyBlock(thermocouple, state -> state.setValue(ThermocoupleBlock.POWER, signal), false);
		scene.world().modifyBlock(wire, state -> state.setValue(RedStoneWireBlock.POWER, signal), false);
		scene.world().modifyBlock(lamp, state -> state.setValue(RedstoneLampBlock.LIT, signal > 0), false);
	}
}
