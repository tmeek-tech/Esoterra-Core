package com.mcremix.ponder;

import com.mcremix.heat.HeatLevel;
import com.mcremix.registry.ModItems;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;
import com.simibubi.create.content.kinetics.steamEngine.PoweredShaftBlockEntity;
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
import net.minecraft.world.phys.Vec3;

/** Ponder scene for a kiln under a Create steam boiler. */
public class BoilerScenes {

	public static void kilnBoiler(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("kiln_boiler", "Heating a steam boiler with a Furnace");
		scene.configureBasePlate(0, 0, 5);
		Scenery.showPlate(scene, util, "kiln/boiler");
		scene.idle(5);

		BlockPos kiln = util.grid().at(3, 1, 3);
		BlockPos tank = util.grid().at(3, 2, 3);
		Selection boiler = util.select().fromTo(3, 2, 3, 4, 2, 4);
		Selection engine = util.select().position(3, 2, 2);
		Selection shaft = util.select().position(3, 2, 0);
		ItemStack[] empty = { ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY };

		scene.world().showSection(util.select().position(kiln), Direction.DOWN);
		scene.idle(10);
		scene.world().showSection(boiler, Direction.DOWN);
		scene.idle(10);
		scene.world().showSection(engine, Direction.SOUTH);
		scene.idle(5);
		scene.world().showSection(shaft, Direction.SOUTH);
		scene.idle(20);

		scene.overlay().showText(80)
			.attachKeyFrame()
			.text("A Furnace heats a steam boiler on top, the way a Blaze Burner does")
			.pointAt(util.vector().blockSurface(kiln, Direction.WEST))
			.placeNearTarget();
		scene.idle(90);

		Vec3 firebox = util.vector().blockSurface(kiln, Direction.WEST).add(0, -0.3, 0);
		scene.overlay().showControls(firebox, Pointing.LEFT, 25).rightClick().withItem(new ItemStack(Items.CHARCOAL));
		scene.idle(10);
		HeatScenes.setKiln(scene, util, kiln, empty, new ItemStack(Items.CHARCOAL, 8), ItemStack.EMPTY, HeatLevel.COLD,
			false);
		scene.idle(20);
		scene.overlay().showControls(firebox, Pointing.LEFT, 25).rightClick().withItem(new ItemStack(Items.FLINT_AND_STEEL));
		scene.idle(10);
		HeatScenes.setKiln(scene, util, kiln, empty, new ItemStack(Items.CHARCOAL, 8), ItemStack.EMPTY, HeatLevel.HOT,
			false);
		power(scene, util, tank, shaft, false);
		scene.overlay().showText(80)
			.attachKeyFrame()
			.text("A Warm or Hot fire only keeps the boiler simmering, like a campfire, and the engine plods along")
			.pointAt(firebox)
			.placeNearTarget();
		scene.idle(90);

		// a Furnace's own fire goes no hotter than Hot, coke or not (0.112.0): boiling takes Searing
		scene.overlay().showControls(firebox, Pointing.LEFT, 30).rightClick().withItem(ModItems.COAL_COKE.asStack());
		scene.idle(10);
		HeatScenes.setKiln(scene, util, kiln, empty, ModItems.COAL_COKE.asStack(8), ItemStack.EMPTY,
			HeatLevel.HOT, false);
		scene.overlay().showText(100)
			.attachKeyFrame()
			.colored(PonderPalette.RED)
			.text("Coal Coke burns no hotter here: a Furnace's own fire stops at Hot. Boiling takes Searing, as on a Beehive Oven's chimney mouth")
			.pointAt(firebox)
			.placeNearTarget();
		scene.idle(110);

		scene.overlay().showText(90)
			.attachKeyFrame()
			.text("Heat from under the furnace passes straight through, so a fed Blaze Burner beneath it boils the boiler")
			.pointAt(util.vector().blockSurface(kiln, Direction.WEST).add(0, -0.45, 0))
			.placeNearTarget();
		scene.idle(100);

		HeatScenes.setKiln(scene, util, kiln, new ItemStack[] { new ItemStack(Items.SAND, 8),
			new ItemStack(Items.CLAY_BALL, 8), ItemStack.EMPTY, ItemStack.EMPTY }, ModItems.COAL_COKE.asStack(7),
			ItemStack.EMPTY, HeatLevel.HOT, true);
		scene.overlay().showText(90)
			.attachKeyFrame()
			.text("Lit, it burns its fuel whether the engine runs or not, and fires its chamber meanwhile")
			.pointAt(util.vector().blockSurface(kiln, Direction.WEST).add(0, 0.2, 0))
			.placeNearTarget();
		scene.idle(100);
		scene.markAsFinished();
	}

	/**
	 * The boiler's gauge and the engine's output: simmering (an eighth of an engine's power, at 16 RPM) or boiling at
	 * one full heat level (the whole engine, at 64 RPM), as Create's steam engine scene shows them.
	 */
	private static void power(CreateSceneBuilder scene, SceneBuildingUtil util, BlockPos tank, Selection shaft,
		boolean boiling) {
		scene.world().modifyBlockEntityNBT(util.select().position(tank), FluidTankBlockEntity.class, nbt -> {
			CompoundTag boiler = nbt.getCompound("Boiler");
			boiler.putBoolean("PassiveHeat", !boiling);
			boiler.putInt("ActiveHeat", boiling ? 1 : 0);
			boiler.putFloat("Supply", 100);
			nbt.put("Boiler", boiler);
		});
		scene.world().modifyBlockEntityNBT(shaft, PoweredShaftBlockEntity.class,
			nbt -> nbt.putFloat("EnginePower", boiling ? 1 : 1 / 8f));
		scene.world().setKineticSpeed(shaft, boiling ? 64 : 16);
	}
}
