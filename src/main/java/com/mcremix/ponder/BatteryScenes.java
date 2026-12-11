package com.mcremix.ponder;

import com.mcremix.registry.ModPegmatites;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;

import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * Ponder scene for the sodium-sulfur battery (Taran's ask, 2026-11-25): a battery two blocks high, joined into one, on a
 * magma block, that stops when its heat is taken away. Its schematic comes from tools/gen_powergrid.py.
 */
public class BatteryScenes {

	public static void sodiumSulfur(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("sodium_sulfur_battery", "Running a Sodium-Sulfur Battery");
		scene.configureBasePlate(0, 0, 5);
		Scenery.showPlate(scene, util, "sodium_sulfur_battery/intro");
		scene.idle(5);

		BlockPos heat = util.grid().at(2, 1, 2);
		BlockPos bottom = util.grid().at(2, 2, 2);
		Selection battery = util.select().fromTo(2, 2, 2, 2, 3, 2);

		scene.world().showSection(util.select().position(heat), Direction.DOWN);
		scene.idle(5);
		scene.world().showSection(battery, Direction.DOWN);
		scene.idle(15);
		scene.overlay().showText(90)
			.attachKeyFrame()
			.text("A Sodium-Sulfur Battery holds four times what a Battery does, and comes full: the molten sodium is the charge")
			.pointAt(util.vector().blockSurface(bottom.above(), Direction.WEST))
			.placeNearTarget();
		scene.idle(100);

		scene.world().setBlock(heat, Blocks.SMOOTH_STONE.defaultBlockState(), true);
		scene.idle(10);
		scene.overlay().showText(80)
			.attachKeyFrame()
			.colored(PonderPalette.RED)
			.text("It only works hot. Cold, it keeps its charge but won't give or take any")
			.pointAt(util.vector().blockSurface(bottom, Direction.WEST))
			.placeNearTarget();
		scene.idle(90);

		scene.world().setBlock(heat, Blocks.MAGMA_BLOCK.defaultBlockState(), true);
		scene.idle(10);
		scene.overlay().showText(90)
			.attachKeyFrame()
			.colored(PonderPalette.GREEN)
			.text("Warm heat or hotter under every block of its bottom wakes it: magma, a campfire, a Blaze Burner or a heater")
			.pointAt(util.vector().blockSurface(heat, Direction.WEST))
			.placeNearTarget();
		scene.idle(100);

		scene.overlay().showText(80)
			.text("Blocks join into one battery as Batteries do, so a tall one needs heat under its base alone. Goggles show its charge")
			.pointAt(util.vector().blockSurface(bottom.above(), Direction.WEST))
			.placeNearTarget();
		scene.idle(90);
		scene.markAsFinished();
	}

	/**
	 * lithium_battery/intro (0.128.0): a lithium battery two blocks high on the plate, a Threshold Switch on its front,
	 * and a campfire lit against its near side, then the runaway shown as smoke and flame over its top, and the burnt
	 * shell it leaves.
	 */
	public static void lithium(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("lithium_battery", "Keeping a Lithium Battery Cool");
		scene.configureBasePlate(0, 0, 5);
		Scenery.showPlate(scene, util, "lithium_battery/intro");
		scene.idle(5);

		BlockPos bottom = util.grid().at(2, 1, 2);
		BlockPos top = bottom.above();
		BlockPos sw = util.grid().at(2, 1, 1);
		BlockPos fire = util.grid().at(1, 1, 2);
		Selection battery = util.select().fromTo(2, 1, 2, 2, 2, 2);

		scene.world().showSection(battery, Direction.DOWN);
		scene.idle(15);
		scene.overlay().showText(90)
			.attachKeyFrame()
			.text("A Lithium Battery holds eight times what a Battery does. It comes three tenths charged, the most one may hold to fly as cargo")
			.pointAt(util.vector().blockSurface(top, Direction.WEST))
			.placeNearTarget();
		scene.idle(100);

		scene.overlay().showText(90)
			.attachKeyFrame()
			.colored(PonderPalette.RED)
			.text("Nothing in it stops a charge: whatever is pushed in past full turns to heat")
			.pointAt(util.vector().blockSurface(top, Direction.WEST))
			.placeNearTarget();
		scene.idle(100);

		scene.world().showSection(util.select().position(sw), Direction.SOUTH);
		scene.idle(10);
		scene.overlay().showText(100)
			.attachKeyFrame()
			.colored(PonderPalette.GREEN)
			.text("A Threshold Switch on it reads its charge: let it stop the generator through a Clutch before it fills")
			.pointAt(util.vector().blockSurface(sw, Direction.NORTH))
			.placeNearTarget();
		scene.idle(110);

		scene.world().showSection(util.select().position(fire), Direction.DOWN);
		scene.idle(10);
		scene.overlay().showText(90)
			.attachKeyFrame()
			.colored(PonderPalette.RED)
			.text("Fire, lava, magma or a lit campfire against it heats it too. Goggles show how hot it is")
			.pointAt(util.vector().topOf(fire))
			.placeNearTarget();
		scene.idle(100);

		scene.effects().emitParticles(util.vector().topOf(top),
			scene.effects().simpleParticleEmitter(ParticleTypes.LARGE_SMOKE, new Vec3(0, .06, 0)), 3, 40);
		scene.idle(20);
		scene.overlay().showText(110)
			.attachKeyFrame()
			.colored(PonderPalette.RED)
			.text("At 150 °C it runs away: it vents smoke, then burns for up to forty seconds, setting fires and heating any lithium battery beside it")
			.pointAt(util.vector().topOf(top))
			.placeNearTarget();
		scene.effects().emitParticles(util.vector().topOf(top),
			scene.effects().simpleParticleEmitter(ParticleTypes.FLAME, new Vec3(0, .04, 0)), 4, 80);
		scene.idle(120);

		// burnt out: the shell is all that is left
		scene.world().setBlocks(battery, ModPegmatites.BURNT_LITHIUM_BATTERY.get().defaultBlockState(), false);
		scene.effects().emitParticles(util.vector().topOf(top),
			scene.effects().simpleParticleEmitter(ParticleTypes.LARGE_SMOKE, new Vec3(0, .05, 0)), 6, 10);
		scene.idle(15);
		scene.overlay().showText(90)
			.attachKeyFrame()
			.text("Burnt out, it is only a shell. Crushed, it gives back some of its cobalt")
			.pointAt(util.vector().blockSurface(top, Direction.WEST))
			.placeNearTarget();
		scene.idle(100);
		scene.markAsFinished();
	}
}
