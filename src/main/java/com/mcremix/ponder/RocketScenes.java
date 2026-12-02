package com.mcremix.ponder;

import com.mcremix.registry.ModItems;
import com.mcremix.registry.ModMoon;
import com.mcremix.registry.ModRocket;
import com.mcremix.rocket.RocketEngineBlock;
import com.mcremix.rocket.RocketSection;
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
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/**
 * Ponder scenes for the rocket (0.47.0): stacking its sections on a launch pad, fuelling it through the pad, reading
 * its sums and the launch; since 0.54.0 its stages and its landing. The flight itself isn't simulated: the rocket is
 * lifted off the pad. Since 0.89.0 its flame and smoke are the ones a launch makes in the world ({@link Plume}). The
 * schematics are tools/gen_rocket.py's: a 7 by 7 plate, the pad in its middle with its vents north and south, two pipes
 * into its west side, the hold's door and the nose's hatch facing west.
 */
public class RocketScenes {
	/** The mouth of the bell of the engine standing on the pad in the middle of the plate, where the world has it. */
	private static final Vec3 BELL = new Vec3(3.5, 2, 3.5);
	/** The pad's middle block, under that bell. */
	private static final BlockPos PAD = new BlockPos(3, 1, 3);
	/** The landing scene's: the bell of an engine standing on the plate, and the moon dust under it. */
	private static final Vec3 LANDER_BELL = new Vec3(3.5, 1, 3.5);
	private static final BlockPos MOON_FLOOR = new BlockPos(3, 0, 3);

	public static void intro(SceneBuilder scene, SceneBuildingUtil util) {
		scene.title("rocket", "Flying to the moon");
		scene.configureBasePlate(0, 0, 7);
		// a rocket 16 blocks tall on its pad: drawn small and low, so its nose and the notes on it stay on screen
		scene.scaleSceneView(0.33f);
		scene.setSceneOffsetY(-3);
		Scenery.showPlate(scene, util, "rocket/intro");
		scene.idle(5);

		// each section's west face, half way along it, at the height of its foot
		BlockPos engine = util.grid().at(2, 2, 3);
		BlockPos kerosene = util.grid().at(2, 4, 3);
		BlockPos oxygen = util.grid().at(2, 6, 3);
		BlockPos hold = util.grid().at(2, 10, 3);
		BlockPos nose = util.grid().at(2, 13, 3);
		Selection rocket = util.select().fromTo(2, 2, 2, 4, 16, 4);
		Vec3 mouth = util.vector().of(3.5, 2.05, 3.5);

		// the pad built of steel casing round andesite bars (0.70.0), forming as the bars go in
		BlockPos padAt = util.grid().at(2, 1, 2);
		Assembling.unform(scene, RocketSection.PAD, padAt, Direction.NORTH);
		scene.world().showSection(Assembling.layer(util, RocketSection.PAD, padAt, Direction.NORTH, 0,
			RocketSection.PAD.heart()), Direction.DOWN);
		scene.idle(10);
		scene.world().showSection(util.select().position(3, 1, 3), Direction.DOWN);
		scene.idle(10);
		Assembling.form(scene, RocketSection.PAD, padAt, Direction.NORTH, util.select().fromTo(2, 1, 2, 4, 1, 4));
		scene.idle(15);
		scene.overlay().showText(80)
			.attachKeyFrame()
			.text("Rockets stand on a Launch Pad: steel casing round andesite bars. Every other section goes down whole, three blocks across")
			.pointAt(util.vector().topOf(3, 1, 4)) // the pad's far side, so the note clears the buttons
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

		scene.world().showSection(util.select().fromTo(0, 1, 2, 1, 1, 2), Direction.EAST);
		scene.world().showSection(util.select().fromTo(0, 1, 4, 1, 1, 4), Direction.EAST);
		scene.idle(15);
		scene.overlay().showText(90)
			.attachKeyFrame()
			.text("Pipe kerosene and liquid oxygen into the pad. Each goes up to its own tanks, lowest first")
			.pointAt(util.vector().topOf(1, 1, 4)) // the far pipe, so the note clears the buttons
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
		Selection engineSection = util.select().fromTo(2, 2, 2, 4, 3, 4);
		heat(scene, engineSection, 0);
		Plume.ignite(scene, BELL, 60);
		scene.idle(60);

		// it climbs, its bell glowing hotter, its smoke rolling out of the pad's vents till it's well up
		ElementLink<WorldSectionElement> flying = scene.world().makeSectionIndependent(rocket);
		scene.world().moveSection(flying, new Vec3(0, 24, 0), 40);
		Plume.fly(scene, flying, BELL, PAD, 1, true, 40);
		for (int level = 1; level <= 3; level++) {
			scene.idle(10);
			heat(scene, engineSection, level);
		}
		scene.idle(20);

		scene.overlay().showText(80)
			.attachKeyFrame()
			.text("From there it flies itself to the moon, over the same spot. Near the ground, whoever boarded first takes over")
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

	public static void stages(SceneBuilder scene, SceneBuildingUtil util) {
		scene.title("rocket_stages", "Rockets in stages");
		scene.configureBasePlate(0, 0, 7);
		// two stages and the nose, 23 blocks over the pad: drawn smaller still than the first rocket
		scene.scaleSceneView(0.26f);
		scene.setSceneOffsetY(-6);
		Scenery.showPlate(scene, util, "rocket/stages");
		scene.idle(5);

		BlockPos decoupler = util.grid().at(2, 10, 3);
		BlockPos hydrogen = util.grid().at(2, 13, 3);
		Selection firstEngine = util.select().fromTo(2, 2, 2, 4, 3, 4);
		Selection secondEngine = util.select().fromTo(2, 11, 2, 4, 12, 4);

		scene.world().showSection(util.select().fromTo(2, 1, 2, 4, 1, 4), Direction.DOWN);
		scene.idle(10);
		scene.world().showSection(util.select().fromTo(2, 2, 2, 4, 9, 4), Direction.DOWN);
		scene.idle(20);
		scene.world().showSection(util.select().fromTo(2, 10, 2, 4, 10, 4), Direction.DOWN);
		scene.idle(15);
		scene.overlay().showText(80)
			.attachKeyFrame()
			.text("Top a stage's tanks with a Rocket Decoupler, and stack the next stage's engine on it")
			.pointAt(util.vector().blockSurface(decoupler, Direction.WEST))
			.placeNearTarget();
		scene.idle(90);

		scene.world().showSection(util.select().fromTo(2, 11, 2, 4, 12, 4), Direction.DOWN);
		scene.idle(10);
		scene.world().showSection(util.select().fromTo(2, 13, 2, 4, 18, 4), Direction.DOWN);
		scene.idle(15);
		scene.overlay().showText(100)
			.attachKeyFrame()
			.text("Upper stages are where liquid hydrogen pays: light for its push, if bulky. Launch soon after fuelling, as it boils off")
			.pointAt(util.vector().blockSurface(hydrogen, Direction.WEST))
			.placeNearTarget();
		Plume.boilOff(scene, util.grid().at(2, 13, 2), 110);
		Plume.boilOff(scene, util.grid().at(2, 15, 2), 110);
		scene.idle(110);
		scene.world().showSection(util.select().fromTo(2, 19, 2, 4, 23, 4), Direction.DOWN);
		scene.idle(20);

		// off on the bottom stage's engine
		heat(scene, firstEngine, 0);
		Plume.ignite(scene, BELL, 20);
		scene.idle(20);
		ElementLink<WorldSectionElement> lower = scene.world().makeSectionIndependent(
			util.select().fromTo(2, 2, 2, 4, 10, 4));
		ElementLink<WorldSectionElement> upper = scene.world().makeSectionIndependent(
			util.select().fromTo(2, 11, 2, 4, 23, 4));
		scene.world().moveSection(lower, new Vec3(0, 4, 0), 40);
		scene.world().moveSection(upper, new Vec3(0, 4, 0), 40);
		Plume.fly(scene, lower, BELL, PAD, 1, true, 70);
		scene.idle(10);
		heat(scene, firstEngine, 1);
		scene.overlay().showText(60)
			.attachKeyFrame()
			.text("The bottom stage burns first")
			.pointAt(util.vector().blockSurface(util.grid().at(2, 4, 3), Direction.WEST).add(0, 4, 0))
			.placeNearTarget();
		scene.idle(15);
		heat(scene, firstEngine, 2);
		scene.idle(45);

		// run dry, it lets go with a puff and falls away for good, trailing vapour, and the next engine lights; the upper
		// stage stays in view, where it was, standing for one high up: its exhaust hits nothing
		unlit(scene, firstEngine);
		heat(scene, secondEngine, 0);
		Plume.burst(scene, ParticleTypes.CLOUD, util.vector().of(3.5, 11 + 4, 3.5), 30, new Vec3(1.4, 0.2, 1.4), 0.15);
		scene.world().moveSection(lower, new Vec3(0, -3, 0), 25);
		Plume.spent(scene, lower, util.vector().of(2, 2, 2), 14);
		Plume.fly(scene, upper, util.vector().of(3.5, 11, 3.5), null, 1, true, 195);
		scene.idle(10);
		scene.world().hideIndependentSection(lower, Direction.DOWN);
		heat(scene, secondEngine, 1);
		scene.idle(15);
		scene.overlay().showText(100)
			.attachKeyFrame()
			.text("Run dry, it drops away for good and the next engine lights. What it sheds, the rest no longer lifts")
			.pointAt(util.vector().blockSurface(util.grid().at(2, 11, 3), Direction.WEST).add(0, 4, 0))
			.placeNearTarget();
		scene.idle(110);
		heat(scene, secondEngine, 2);
		scene.world().moveSection(upper, new Vec3(0, 30, 0), 50);
		scene.idle(60);
		scene.markAsFinished();
	}

	public static void landing(SceneBuilder scene, SceneBuildingUtil util) {
		scene.title("rocket_landing", "Landing a rocket");
		scene.configureBasePlate(0, 0, 7);
		scene.scaleSceneView(0.42f);
		scene.setSceneOffsetY(-3);
		Scenery.showPlate(scene, util, "rocket/landing");
		scene.idle(10);

		Selection engine = util.select().fromTo(2, 1, 2, 4, 2, 4);
		BlockPos fin = util.grid().at(2, 1, 3);
		BlockPos nose = util.grid().at(2, 9, 3);

		// down out of the black sky on its engine, slowing to a hover, its exhaust throwing up the dust under it
		heat(scene, engine, 1);
		ElementLink<WorldSectionElement> lander = scene.world().showIndependentSection(
			util.select().fromTo(2, 1, 2, 4, 13, 4), Direction.DOWN);
		scene.world().moveSection(lander, new Vec3(0, 9, 0), 0);
		scene.world().moveSection(lander, new Vec3(0, -5, 0), 40);
		Plume.fly(scene, lander, LANDER_BELL, MOON_FLOOR, 0.6, false, 140);
		scene.idle(40);
		scene.overlay().showText(90)
			.attachKeyFrame()
			.text("Near the ground, whoever boarded first flies it down: W and S work the throttle, with height, sink rate and fuel on screen")
			.pointAt(util.vector().blockSurface(nose, Direction.WEST).add(0, 4, 0))
			.placeNearTarget();
		scene.idle(100);

		// gently down
		scene.world().moveSection(lander, new Vec3(0, -4, 0), 50);
		Plume.fly(scene, lander, LANDER_BELL, MOON_FLOOR, 0.45, false, 50);
		scene.idle(50);
		unlit(scene, engine);
		scene.idle(10);
		scene.overlay().showText(80)
			.attachKeyFrame()
			.colored(PonderPalette.GREEN)
			.text("Down at 3 m/s or less, it stands ready to fly home")
			.pointAt(util.vector().blockSurface(fin, Direction.WEST))
			.placeNearTarget();
		scene.idle(90);

		// up a little way and down too fast, a cloud of dust thrown up where it hits
		heat(scene, engine, 1);
		scene.world().moveSection(lander, new Vec3(0, 5, 0), 30);
		Plume.fly(scene, lander, LANDER_BELL, MOON_FLOOR, 0.8, false, 30);
		scene.idle(30);
		unlit(scene, engine);
		scene.idle(10);
		scene.world().moveSection(lander, new Vec3(0, -5, 0), 10);
		scene.idle(10);
		scene.world().modifyBlocks(engine,
			s -> s.hasProperty(RocketEngineBlock.CRUMPLED) ? s.setValue(RocketEngineBlock.CRUMPLED, true) : s, false);
		Plume.burst(scene, new BlockParticleOption(ParticleTypes.BLOCK, ModMoon.REGOLITH.getDefaultState()),
			util.vector().of(3.5, 1.1, 3.5), 24, new Vec3(1.4, 0.1, 1.4), 0.15);
		scene.overlay().showText(70)
			.attachKeyFrame()
			.colored(PonderPalette.RED)
			.text("Any faster and its legs crumple")
			.pointAt(util.vector().blockSurface(fin, Direction.WEST))
			.placeNearTarget();
		scene.idle(80);

		scene.overlay().showControls(util.vector().blockSurface(fin, Direction.WEST), Pointing.LEFT, 40)
			.rightClick()
			.withItem(ModItems.TITANIUM_SHEET.asStack(RocketEngineBlock.MEND_SHEETS));
		scene.idle(10);
		scene.world().modifyBlocks(engine,
			s -> s.hasProperty(RocketEngineBlock.CRUMPLED) ? s.setValue(RocketEngineBlock.CRUMPLED, false) : s, false);
		Plume.burst(scene, new BlockParticleOption(ParticleTypes.BLOCK, ModRocket.ROCKET_ENGINE.getDefaultState()),
			util.vector().of(3.5, 1.3, 3.5), 24, new Vec3(1.2, 0.2, 1.2), 0.1);
		scene.overlay().showText(80)
			.attachKeyFrame()
			.text("Mend them with 4 Titanium Sheets. Until then, it stays put")
			.pointAt(util.vector().blockSurface(fin, Direction.WEST))
			.placeNearTarget();
		scene.idle(90);

		scene.overlay().showText(70)
			.text("With no player aboard, it lands itself, gently")
			.pointAt(util.vector().blockSurface(nose, Direction.WEST))
			.placeNearTarget();
		scene.idle(80);
		scene.markAsFinished();
	}

	/** An engine's bell lit, {@code level} steps of three hotter than when it lights. */
	static void heat(SceneBuilder scene, Selection engine, int level) {
		scene.world().modifyBlocks(engine, s -> s.hasProperty(RocketEngineBlock.LIT)
			? s.setValue(RocketEngineBlock.LIT, true).setValue(RocketEngineBlock.HEAT, level) : s, false);
	}

	/** An engine gone out. */
	static void unlit(SceneBuilder scene, Selection engine) {
		scene.world().modifyBlocks(engine, s -> s.hasProperty(RocketEngineBlock.LIT)
			? s.setValue(RocketEngineBlock.LIT, false).setValue(RocketEngineBlock.HEAT, 0) : s, false);
	}

}
