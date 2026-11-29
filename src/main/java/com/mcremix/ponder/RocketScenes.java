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
import net.minecraft.world.phys.Vec3;

/**
 * Ponder scene for the rocket (0.47.0): stacking its sections on a launch pad, fuelling it through the pad, reading
 * its sums and the launch. The flight itself isn't simulated: the rocket is lifted off the pad, its flame and smoke are
 * particles. The schematic is tools/gen_rocket.py's: a 7 by 7 plate, the pad in its middle, a pipe into the pad's west
 * side and one into its north, the hold's door and the nose's hatch facing west.
 */
public class RocketScenes {

	public static void intro(SceneBuilder scene, SceneBuildingUtil util) {
		scene.title("rocket", "Flying to the moon");
		scene.configureBasePlate(0, 0, 7);
		// a rocket 16 blocks tall on its pad: drawn small and low, so its nose and the notes on it stay on screen
		scene.scaleSceneView(0.35f);
		scene.setSceneOffsetY(-4);
		Scenery.showPlate(scene, util, "rocket/intro");
		scene.idle(5);

		// each section's west face, half way along it, at the height of its foot
		BlockPos pad = util.grid().at(2, 1, 3);
		BlockPos engine = util.grid().at(2, 2, 3);
		BlockPos kerosene = util.grid().at(2, 4, 3);
		BlockPos oxygen = util.grid().at(2, 6, 3);
		BlockPos hold = util.grid().at(2, 10, 3);
		BlockPos nose = util.grid().at(2, 13, 3);
		Selection rocket = util.select().fromTo(2, 2, 2, 4, 16, 4);
		Vec3 mouth = util.vector().of(3.5, 2.05, 3.5);

		scene.world().showSection(util.select().fromTo(2, 1, 2, 4, 1, 4), Direction.DOWN);
		scene.idle(15);
		scene.overlay().showText(80)
			.attachKeyFrame()
			.text("Rockets stand on a Launch Pad. Every section goes down whole, three blocks across")
			.pointAt(util.vector().blockSurface(pad, Direction.WEST))
			.placeNearTarget();
		scene.idle(90);

		scene.world().showSection(util.select().fromTo(2, 2, 2, 4, 3, 4), Direction.DOWN);
		scene.idle(15);
		scene.overlay().showText(70)
			.attachKeyFrame()
			.text("The Rocket Engine goes first, standing on its fins")
			.pointAt(util.vector().blockSurface(engine, Direction.WEST))
			.placeNearTarget();
		scene.idle(80);

		scene.world().showSection(util.select().fromTo(2, 4, 2, 4, 5, 4), Direction.DOWN);
		scene.idle(10);
		scene.world().showSection(util.select().fromTo(2, 6, 2, 4, 7, 4), Direction.DOWN);
		scene.idle(10);
		scene.world().showSection(util.select().fromTo(2, 8, 2, 4, 9, 4), Direction.DOWN);
		scene.idle(15);
		scene.overlay().showText(100)
			.attachKeyFrame()
			.text("Then the tanks: kerosene in titanium, liquid oxygen in aluminium. About two oxygen tanks burn with each kerosene tank, or some fuel goes unburnt")
			.pointAt(util.vector().blockSurface(oxygen, Direction.WEST))
			.placeNearTarget();
		scene.idle(110);
		scene.overlay().showText(70)
			.text("More tanks go further, but weigh more too")
			.pointAt(util.vector().blockSurface(kerosene, Direction.WEST))
			.placeNearTarget();
		scene.idle(80);

		scene.world().showSection(util.select().fromTo(2, 10, 2, 4, 11, 4), Direction.DOWN);
		scene.idle(15);
		scene.overlay().showText(70)
			.attachKeyFrame()
			.text("A Cargo Hold over the tanks takes a double chest's worth along")
			.pointAt(util.vector().blockSurface(hold, Direction.WEST))
			.placeNearTarget();
		scene.idle(80);

		scene.world().showSection(util.select().fromTo(2, 12, 2, 4, 16, 4), Direction.DOWN);
		scene.idle(15);
		scene.overlay().showText(70)
			.attachKeyFrame()
			.text("The Rocket Nose tops it off, its cabin seating three")
			.pointAt(util.vector().blockSurface(nose, Direction.WEST))
			.placeNearTarget();
		scene.idle(80);

		scene.world().showSection(util.select().fromTo(0, 1, 3, 1, 1, 3), Direction.EAST);
		scene.world().showSection(util.select().fromTo(3, 1, 0, 3, 1, 1), Direction.SOUTH);
		scene.idle(15);
		scene.overlay().showText(90)
			.attachKeyFrame()
			.text("Pipe kerosene and liquid oxygen into the pad. Each goes up to its own tanks, lowest first")
			.pointAt(util.vector().blockSurface(util.grid().at(1, 1, 3), Direction.UP))
			.placeNearTarget();
		scene.idle(100);

		scene.overlay().showControls(util.vector().blockSurface(nose, Direction.WEST), Pointing.LEFT, 60)
			.withItem(AllItems.GOGGLES.asStack());
		scene.overlay().showText(90)
			.attachKeyFrame()
			.text("Through Goggles, any section says whether the rocket can make the trip, and what's stopping it")
			.pointAt(util.vector().blockSurface(nose, Direction.WEST))
			.placeNearTarget();
		scene.idle(100);

		scene.overlay().showControls(util.vector().blockSurface(nose, Direction.WEST), Pointing.LEFT, 40)
			.rightClick();
		scene.overlay().showText(100)
			.attachKeyFrame()
			.text("Use the nose to take a seat. From there, use it again or power the pad to start a ten second count")
			.pointAt(util.vector().blockSurface(nose, Direction.WEST))
			.placeNearTarget();
		scene.idle(110);

		scene.overlay().showText(60)
			.text("The engine lights at three")
			.pointAt(mouth)
			.placeNearTarget();
		scene.idle(20);
		scene.world().modifyBlocks(util.select().fromTo(2, 2, 2, 4, 3, 4),
			s -> s.hasProperty(RocketEngineBlock.LIT) ? s.setValue(RocketEngineBlock.LIT, true) : s, false);
		scene.effects().emitParticles(mouth,
			scene.effects().simpleParticleEmitter(ParticleTypes.FLAME, new Vec3(0, -0.25, 0)), 4, 60);
		scene.effects().emitParticles(util.vector().of(3.5, 2.1, 3.5),
			scene.effects().simpleParticleEmitter(ParticleTypes.CLOUD, new Vec3(0.2, 0.02, 0.15)), 3, 60);
		scene.idle(60);

		ElementLink<WorldSectionElement> flying = scene.world().makeSectionIndependent(rocket);
		scene.world().moveSection(flying, new Vec3(0, 24, 0), 40);
		scene.effects().emitParticles(util.vector().of(3.5, 2.1, 3.5),
			scene.effects().simpleParticleEmitter(ParticleTypes.CLOUD, new Vec3(-0.2, 0.02, 0.15)), 4, 30);
		scene.effects().emitParticles(util.vector().of(3.5, 2.5, 3.5),
			scene.effects().simpleParticleEmitter(ParticleTypes.LARGE_SMOKE, new Vec3(0, 0.05, 0)), 3, 30);
		scene.idle(50);

		scene.overlay().showText(80)
			.attachKeyFrame()
			.text("From there it flies itself to the moon, landing over the same spot")
			.pointAt(util.vector().topOf(util.grid().at(3, 1, 3)))
			.placeNearTarget();
		scene.idle(90);
		scene.overlay().showControls(util.vector().topOf(util.grid().at(3, 1, 3)), Pointing.DOWN, 50)
			.withItem(new ItemStack(Items.BUCKET));
		scene.overlay().showText(80)
			.colored(PonderPalette.RED)
			.text("Pack fuel for the way home too, though leaving the moon takes about a quarter as much")
			.pointAt(util.vector().topOf(util.grid().at(3, 1, 3)))
			.placeNearTarget();
		scene.idle(90);
		scene.markAsFinished();
	}
}
