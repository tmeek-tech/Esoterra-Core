package com.mcremix.ponder;

import com.mcremix.fluids.Chemical;
import com.mcremix.heat.HeatLevel;
import com.mcremix.platinum.PalladiumMembraneBlock;
import com.mcremix.registry.ModPlatinum;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;

import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.fluids.FluidStack;

/**
 * Ponder scene for the Palladium Membrane (0.126.0, cards 49 and 51's picks): a membrane on a Furnace, fuel gas pumped
 * into its west end, and the hydrogen and methane it pushes out into a tank on its top and one against its east end;
 * then the fire going out with gas still in it, the foil cracking, and a palladium foil mending it. A Ponder level is a
 * client's, where the membrane never works: the scene fills the tanks and cracks it itself. The schematic is
 * tools/gen_platinum.py's membrane/intro.
 */
public class MembraneScenes {
	public static void intro(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("palladium_membrane", "Parting hydrogen from fuel gas with a Palladium Membrane");
		scene.configureBasePlate(0, 0, 5);
		Scenery.showPlate(scene, util, "membrane/intro");
		scene.idle(5);

		BlockPos furnace = util.grid().at(2, 1, 0);
		BlockPos membrane = util.grid().at(2, 2, 0);
		BlockPos pump = util.grid().at(1, 2, 0);
		BlockPos fuelTank = util.grid().at(0, 1, 0);
		BlockPos methaneTank = util.grid().at(3, 1, 0);
		BlockPos hydrogenTank = util.grid().at(2, 3, 0);
		Selection drive = util.select().position(pump).add(util.select().fromTo(0, 3, 0, 1, 3, 0));

		setTank(scene, util, methaneTank, FluidStack.EMPTY);
		setTank(scene, util, hydrogenTank, FluidStack.EMPTY);
		scene.world().showSection(util.select().position(furnace), Direction.DOWN);
		scene.idle(10);
		scene.world().showSection(util.select().position(membrane), Direction.DOWN);
		scene.idle(15);
		scene.overlay().showText(90)
			.attachKeyFrame()
			.text("A Palladium Membrane is a palladium foil in a steel case, set over heat: a Furnace, or anything that heats a basin")
			.pointAt(util.vector().blockSurface(membrane, Direction.NORTH))
			.placeNearTarget();
		scene.idle(100);

		heat(scene, util, furnace, HeatLevel.HOT);
		scene.idle(10);
		scene.overlay().showText(90)
			.text("Hot or hotter, hydrogen soaks straight through palladium, and nothing else does")
			.pointAt(util.vector().topOf(membrane))
			.placeNearTarget();
		scene.idle(100);

		scene.world().showSection(util.select().fromTo(0, 1, 0, 0, 2, 0).add(util.select().position(pump)),
			Direction.EAST);
		scene.idle(5);
		scene.world().showSection(util.select().fromTo(0, 3, 0, 1, 3, 0), Direction.DOWN);
		scene.idle(5);
		scene.world().showSection(util.select().fromTo(3, 1, 0, 3, 2, 0), Direction.WEST);
		scene.idle(5);
		scene.world().showSection(util.select().position(hydrogenTank), Direction.DOWN);
		scene.idle(10);
		scene.world().setKineticSpeed(drive, 32);
		scene.overlay().showText(100)
			.attachKeyFrame()
			.text("Pump fuel gas in at an end. It pushes the hydrogen out of its top and the methane out of its other end, into tanks set against them")
			.pointAt(util.vector().blockSurface(pump, Direction.NORTH))
			.placeNearTarget();
		for (int step = 1; step <= 4; step++) {
			scene.idle(25);
			setTank(scene, util, fuelTank, Chemical.FUEL_GAS.stack(12000 - step * 1000));
			setTank(scene, util, hydrogenTank, Chemical.HYDROGEN.stack(step * 500));
			setTank(scene, util, methaneTank, Chemical.METHANE.stack(step * 500));
		}
		scene.idle(10);
		scene.overlay().showText(90)
			.text("Half of fuel gas is hydrogen: a bucket of it gives half a bucket of each, faster the hotter it is")
			.pointAt(util.vector().blockSurface(hydrogenTank, Direction.NORTH))
			.placeNearTarget();
		scene.idle(100);

		scene.world().setKineticSpeed(drive, 0);
		heat(scene, util, furnace, HeatLevel.COLD);
		scene.idle(15);
		scene.overlay().showText(100)
			.attachKeyFrame()
			.colored(PonderPalette.RED)
			.text("Hydrogen in it below Hot turns the palladium brittle, and within 5 seconds it cracks")
			.pointAt(util.vector().blockSurface(membrane, Direction.NORTH))
			.placeNearTarget();
		scene.idle(40);
		scene.world().modifyBlock(membrane, state -> state.setValue(PalladiumMembraneBlock.CRACKED, true), false);
		scene.effects().emitParticles(util.vector().blockSurface(membrane, Direction.NORTH).add(0, 0, -.1),
			scene.effects().simpleParticleEmitter(ParticleTypes.CLOUD, new Vec3(0, .02, -.03)), 4, 2);
		scene.idle(70);
		scene.overlay().showText(100)
			.text("Heat it before the gas goes in, and let it run dry before the fire goes out. A Thermocouple can stop the pump in time")
			.pointAt(util.vector().blockSurface(furnace, Direction.NORTH))
			.placeNearTarget();
		scene.idle(110);

		scene.overlay().showControls(util.vector().blockSurface(membrane, Direction.NORTH), Pointing.LEFT, 60)
			.rightClick().withItem(new ItemStack(ModPlatinum.PALLADIUM_FOIL.get()));
		scene.idle(15);
		scene.world().modifyBlock(membrane, state -> state.setValue(PalladiumMembraneBlock.CRACKED, false), false);
		scene.overlay().showText(80)
			.attachKeyFrame()
			.colored(PonderPalette.GREEN)
			.text("A cracked one parts nothing until a Palladium Foil mends it")
			.pointAt(util.vector().blockSurface(membrane, Direction.NORTH))
			.placeNearTarget();
		scene.idle(90);
		scene.markAsFinished();
	}

	private static void heat(CreateSceneBuilder scene, SceneBuildingUtil util, BlockPos furnace, HeatLevel heat) {
		boolean lit = heat != HeatLevel.COLD;
		HeatScenes.setKiln(scene, util, furnace, new ItemStack[] { ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY,
			ItemStack.EMPTY }, lit ? new ItemStack(Items.COAL, 8) : ItemStack.EMPTY, ItemStack.EMPTY, heat, false);
	}

	private static void setTank(CreateSceneBuilder scene, SceneBuildingUtil util, BlockPos tank, FluidStack fluid) {
		scene.world().modifyBlockEntityNBT(util.select().position(tank), FluidTankBlockEntity.class,
			nbt -> nbt.put("TankContent", fluid.writeToNBT(new CompoundTag())));
	}
}
