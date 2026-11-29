package com.mcremix.ponder;

import com.mcremix.rocket.RocketEngineBlock;
import com.simibubi.create.AllItems;

import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.element.ElementLink;
import net.createmod.ponder.api.element.WorldSectionElement;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Ponder scene for the rocket (0.46.0): building one, reading its Flight Computer, and the launch. The flight itself
 * isn't simulated: the rocket is lifted off the plate, its flame and smoke are particles.
 */
public class RocketScenes {

	public static void intro(SceneBuilder scene, SceneBuildingUtil util) {
		scene.title("rocket", "Flying to the moon");
		scene.configureBasePlate(0, 0, 5);
		scene.scaleSceneView(0.8f);
		scene.showBasePlate();
		scene.idle(5);

		BlockPos nozzle = util.grid().at(2, 1, 2);
		BlockPos chamber = util.grid().at(2, 2, 2);
		BlockPos oxygen = util.grid().at(2, 3, 2);
		BlockPos kerosene = util.grid().at(2, 4, 2);
		BlockPos seat = util.grid().at(2, 5, 2);
		BlockPos computer = util.grid().at(3, 5, 2);
		Selection rocket = util.select().fromTo(nozzle, computer);
		Vec3 mouth = util.vector().of(2.5, 1.05, 2.5);

		scene.world().showSection(util.select().fromTo(nozzle, chamber), Direction.DOWN);
		scene.idle(15);
		scene.overlay().showText(80)
			.attachKeyFrame()
			.text("A rocket is a glued contraption. It starts with a Rocket Engine, nozzle down")
			.pointAt(util.vector().blockSurface(chamber, Direction.WEST))
			.placeNearTarget();
		scene.idle(90);

		scene.world().showSection(util.select().position(oxygen), Direction.DOWN);
		scene.idle(10);
		scene.world().showSection(util.select().position(kerosene), Direction.DOWN);
		scene.idle(15);
		scene.overlay().showText(90)
			.attachKeyFrame()
			.text("Then its fuel: liquid oxygen in copper, brass or aluminium, as it cracks steel and iron, and kerosene in anything. Keep aluminium off the engine: it melts")
			.pointAt(util.vector().blockSurface(oxygen, Direction.WEST))
			.placeNearTarget();
		scene.idle(100);
		scene.overlay().showText(70)
			.text("Any size of tank will do. More fuel goes further, but weighs more too")
			.pointAt(util.vector().blockSurface(kerosene, Direction.WEST))
			.placeNearTarget();
		scene.idle(80);

		scene.world().showSection(util.select().position(seat), Direction.DOWN);
		scene.idle(10);
		scene.world().showSection(util.select().position(computer), Direction.DOWN);
		scene.idle(15);
		scene.overlay().chaseBoundingBoxOutline(PonderPalette.GREEN, rocket,
			new AABB(nozzle).minmax(new AABB(computer)), 90);
		scene.overlay().showText(80)
			.attachKeyFrame()
			.text("A seat for the pilot and a Flight Computer go on top, everything glued together")
			.pointAt(util.vector().blockSurface(computer, Direction.WEST))
			.placeNearTarget();
		scene.idle(100);

		scene.overlay().showControls(util.vector().topOf(computer), Pointing.DOWN, 60)
			.withItem(AllItems.GOGGLES.asStack());
		scene.overlay().showText(90)
			.attachKeyFrame()
			.text("Through Goggles, it says whether the rocket can make the trip, and what's stopping it")
			.pointAt(util.vector().blockSurface(computer, Direction.WEST))
			.placeNearTarget();
		scene.idle(100);

		scene.overlay().showControls(util.vector().blockSurface(computer, Direction.WEST), Pointing.LEFT, 40)
			.rightClick();
		scene.overlay().showText(90)
			.attachKeyFrame()
			.text("To launch, sit in the seat and use the computer, or give it a redstone signal")
			.pointAt(util.vector().blockSurface(computer, Direction.WEST))
			.placeNearTarget();
		scene.idle(100);

		scene.overlay().showText(70)
			.text("It counts down from ten and lights the engine at three")
			.pointAt(mouth)
			.placeNearTarget();
		scene.idle(20);
		scene.world().modifyBlocks(util.select().fromTo(nozzle, chamber),
			s -> s.setValue(RocketEngineBlock.LIT, true), false);
		scene.effects().emitParticles(mouth,
			scene.effects().simpleParticleEmitter(ParticleTypes.FLAME, new Vec3(0, -0.25, 0)), 3, 60);
		scene.effects().emitParticles(util.vector().of(2.5, 1.1, 2.5),
			scene.effects().simpleParticleEmitter(ParticleTypes.CLOUD, new Vec3(0.15, 0.02, 0.1)), 2, 60);
		scene.idle(60);

		ElementLink<WorldSectionElement> flying = scene.world().makeSectionIndependent(rocket);
		scene.world().moveSection(flying, new Vec3(0, 14, 0), 40);
		scene.effects().emitParticles(util.vector().of(2.5, 1.1, 2.5),
			scene.effects().simpleParticleEmitter(ParticleTypes.CLOUD, new Vec3(-0.15, 0.02, 0.1)), 3, 30);
		scene.effects().emitParticles(util.vector().of(2.5, 1.5, 2.5),
			scene.effects().simpleParticleEmitter(ParticleTypes.LARGE_SMOKE, new Vec3(0, 0.05, 0)), 2, 30);
		scene.idle(50);

		scene.overlay().showText(90)
			.attachKeyFrame()
			.text("From there it flies itself, all the way to the moon, landing over the same spot")
			.pointAt(util.vector().topOf(nozzle.below()))
			.placeNearTarget();
		scene.idle(100);
		scene.overlay().showControls(util.vector().topOf(nozzle.below()), Pointing.DOWN, 50)
			.withItem(new ItemStack(Items.BUCKET));
		scene.overlay().showText(80)
			.colored(PonderPalette.RED)
			.text("Pack fuel for the way home too, though leaving the moon takes a quarter as much")
			.pointAt(util.vector().topOf(nozzle.below()))
			.placeNearTarget();
		scene.idle(90);
		scene.markAsFinished();
	}
}
