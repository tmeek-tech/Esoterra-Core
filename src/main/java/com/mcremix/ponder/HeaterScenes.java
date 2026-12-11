package com.mcremix.ponder;

import com.mcremix.fluids.Chemical;
import com.mcremix.hardmetals.ElementHeaterBlock;
import com.mcremix.registry.ModHardMetals;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock;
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
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.fluids.FluidStack;

/**
 * Ponder scene for the heat ladder of electric heaters (0.127.0, card 52's pick): Power Grid's Basin Heater, wound with
 * iron and stopping at Hot; a Nichrome Heater beside it, holding Searing in air; and a Tungsten Heater, superheating its
 * basin with argon pumped into it from a tank at its far side, then running dry, burning out, and mended with a filament,
 * reading left to right from iron to tungsten. Each
 * heater's look is set by hand: a Ponder level runs no circuit, and only the server works out a heater's heat. The
 * schematic is tools/gen_hard_metals.py's element_heater/intro.
 */
public class HeaterScenes {
	public static void intro(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("element_heater", "Hotter heaters: nichrome and tungsten");
		scene.configureBasePlate(0, 0, 5);
		Scenery.showPlate(scene, util, "element_heater/intro");
		scene.idle(5);

		// left to right on the screen, iron to tungsten: x runs right to left from this side
		BlockPos iron = util.grid().at(3, 1, 2);
		BlockPos nichrome = util.grid().at(2, 1, 2);
		BlockPos tungsten = util.grid().at(1, 1, 2);
		BlockPos pump = util.grid().at(1, 1, 3);
		BlockPos tank = util.grid().at(1, 1, 4);
		Selection drive = util.select().position(pump).add(util.select().fromTo(1, 2, 3, 1, 2, 4));

		scene.world().showSection(util.select().fromTo(3, 1, 2, 3, 2, 2), Direction.DOWN);
		scene.idle(15);
		glow(scene, iron, BlazeBurnerBlock.HeatLevel.KINDLED);
		scene.overlay().showText(100)
			.attachKeyFrame()
			.text("Power Grid's Basin Heater is wound with iron wire, which scales and sags past a dull red: however hard you drive it, it stops at Hot")
			.pointAt(util.vector().blockSurface(iron, Direction.NORTH))
			.placeNearTarget();
		scene.idle(110);

		scene.world().showSection(util.select().fromTo(2, 1, 2, 2, 2, 2), Direction.DOWN);
		scene.idle(15);
		glow(scene, nichrome, BlazeBurnerBlock.HeatLevel.KINDLED);
		scene.overlay().showText(100)
			.attachKeyFrame()
			.text("A Nichrome Heater holds a bright orange Searing in plain air, as a toaster's wire does for years. Wire it as you would Power Grid's")
			.pointAt(util.vector().blockSurface(nichrome, Direction.NORTH))
			.placeNearTarget();
		scene.idle(110);

		scene.world().showSection(util.select().fromTo(1, 1, 2, 1, 2, 2), Direction.DOWN);
		scene.idle(15);
		scene.overlay().showText(90)
			.attachKeyFrame()
			.text("A Tungsten Heater goes white hot: Blazing, and it superheats a basin. But past red heat, tungsten burns in air")
			.pointAt(util.vector().blockSurface(tungsten, Direction.NORTH))
			.placeNearTarget();
		scene.idle(100);

		setTank(scene, util, tank, Chemical.ARGON.stack(4000));
		scene.world().showSection(util.select().position(tank), Direction.DOWN);
		scene.idle(5);
		scene.world().showSection(util.select().position(pump), Direction.DOWN);
		scene.idle(5);
		scene.world().showSection(util.select().fromTo(1, 2, 3, 1, 2, 4), Direction.DOWN);
		scene.idle(10);
		scene.world().setKineticSpeed(drive, 32);
		scene.idle(10);
		glow(scene, tungsten, BlazeBurnerBlock.HeatLevel.SEETHING);
		scene.overlay().showText(100)
			.text("So pump argon into it, at any side but its top. It holds a bucket, and a bucket lasts it about 17 minutes of heating")
			.pointAt(util.vector().blockSurface(pump, Direction.WEST))
			.placeNearTarget();
		scene.idle(110);

		scene.world().setKineticSpeed(drive, 0);
		setTank(scene, util, tank, FluidStack.EMPTY);
		scene.idle(10);
		scene.overlay().showText(80)
			.attachKeyFrame()
			.colored(PonderPalette.RED)
			.text("Run dry while hot, it smokes for two seconds and burns out")
			.pointAt(util.vector().topOf(tungsten))
			.placeNearTarget();
		scene.idle(20);
		Vec3 top = util.vector().blockSurface(tungsten, Direction.NORTH).add(0, .25, -.05);
		scene.effects().emitParticles(top,
			scene.effects().simpleParticleEmitter(ParticleTypes.SMOKE, new Vec3(0, .03, -.02)), 2, 30);
		scene.idle(40);
		scene.effects().emitParticles(top,
			scene.effects().simpleParticleEmitter(ParticleTypes.LARGE_SMOKE, new Vec3(0, .04, -.02)), 6, 2);
		scene.world().modifyBlock(tungsten, state -> state.setValue(ElementHeaterBlock.BURNT, true)
			.setValue(ElementHeaterBlock.HEAT_LEVEL, BlazeBurnerBlock.HeatLevel.NONE), false);
		scene.idle(40);

		scene.overlay().showControls(util.vector().blockSurface(tungsten, Direction.NORTH), Pointing.LEFT, 60)
			.rightClick().withItem(new ItemStack(ModHardMetals.TUNGSTEN_FILAMENT.get()));
		scene.idle(15);
		scene.world().modifyBlock(tungsten, state -> state.setValue(ElementHeaterBlock.BURNT, false), false);
		scene.overlay().showText(80)
			.attachKeyFrame()
			.colored(PonderPalette.GREEN)
			.text("A Tungsten Filament mends it. Keep the argon coming")
			.pointAt(util.vector().blockSurface(tungsten, Direction.NORTH))
			.placeNearTarget();
		scene.idle(90);
		scene.markAsFinished();
	}

	/** A heater's look at {@code heat}, as the server would set it from its temperature. */
	private static void glow(CreateSceneBuilder scene, BlockPos heater, BlazeBurnerBlock.HeatLevel heat) {
		scene.world().modifyBlock(heater, state -> state.setValue(ElementHeaterBlock.HEAT_LEVEL, heat), false);
	}

	private static void setTank(CreateSceneBuilder scene, SceneBuildingUtil util, BlockPos tank, FluidStack fluid) {
		scene.world().modifyBlockEntityNBT(util.select().position(tank), FluidTankBlockEntity.class,
			nbt -> nbt.put("TankContent", fluid.writeToNBT(new CompoundTag())));
	}
}
