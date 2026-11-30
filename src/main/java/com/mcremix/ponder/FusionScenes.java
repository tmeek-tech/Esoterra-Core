package com.mcremix.ponder;

import com.mcremix.fusion.FusionHeaterBlock;
import com.mcremix.fusion.FusionHeaterBlockEntity;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;
import com.simibubi.create.content.kinetics.steamEngine.PoweredShaftBlockEntity;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;

import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;

/**
 * Ponder scene for the fusion heater (0.54.0): helium-3 piped into it, under a steam boiler with an engine on it, as the
 * Furnace's boiler scene stands. The schematic is tools/gen_rocket.py's: a 5 by 5 plate, the heater under one corner of
 * a 2 by 2 boiler, the engine on the boiler's north side and its shaft, a steel pipe into the heater's west side.
 */
public class FusionScenes {

	public static void intro(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("fusion_heater", "Boiling with helium-3");
		scene.configureBasePlate(0, 0, 5);
		Scenery.showPlate(scene, util, "fusion_heater/intro");
		scene.idle(5);

		BlockPos heater = util.grid().at(3, 1, 3);
		BlockPos tank = util.grid().at(3, 2, 3);
		Selection shaft = util.select().position(3, 2, 0);

		scene.world().showSection(util.select().position(heater), Direction.DOWN);
		scene.idle(10);
		scene.world().showSection(util.select().fromTo(0, 1, 3, 2, 1, 3), Direction.EAST);
		scene.idle(15);
		scene.overlay().showText(90)
			.attachKeyFrame()
			.text("Moon dust fired Blazing in a Furnace gives off helium-3. Pipe it into the Fusion Heater's side")
			.pointAt(util.vector().blockSurface(util.grid().at(1, 1, 3), Direction.UP))
			.placeNearTarget();
		scene.idle(100);

		scene.world().showSection(util.select().fromTo(3, 2, 3, 4, 2, 4), Direction.DOWN);
		scene.idle(10);
		scene.world().showSection(util.select().position(3, 2, 2), Direction.SOUTH);
		scene.idle(5);
		scene.world().showSection(shaft, Direction.SOUTH);
		scene.idle(20);
		scene.overlay().showText(80)
			.attachKeyFrame()
			.text("It burns only while the boiler over it has an engine or whistle to drive")
			.pointAt(util.vector().blockSurface(heater, Direction.WEST))
			.placeNearTarget();
		scene.idle(20);

		scene.world().modifyBlock(heater, s -> s.setValue(FusionHeaterBlock.LIT, true), false);
		scene.world().modifyBlockEntityNBT(util.select().position(tank), FluidTankBlockEntity.class, nbt -> {
			CompoundTag boiler = nbt.getCompound("Boiler");
			boiler.putBoolean("PassiveHeat", false);
			boiler.putInt("ActiveHeat", (int) FusionHeaterBlockEntity.HEAT);
			boiler.putFloat("Supply", 100);
			nbt.put("Boiler", boiler);
		});
		scene.world().modifyBlockEntityNBT(shaft, PoweredShaftBlockEntity.class, nbt -> nbt.putFloat("EnginePower", 1));
		scene.world().setKineticSpeed(shaft, 64);
		scene.idle(70);

		scene.overlay().showControls(util.vector().blockSurface(heater, Direction.WEST), Pointing.LEFT, 60)
			.withItem(AllItems.GOGGLES.asStack());
		scene.overlay().showText(80)
			.attachKeyFrame()
			.text("Through Goggles, it says how long its helium-3 will last")
			.pointAt(util.vector().blockSurface(heater, Direction.WEST))
			.placeNearTarget();
		scene.idle(90);
		scene.markAsFinished();
	}
}
