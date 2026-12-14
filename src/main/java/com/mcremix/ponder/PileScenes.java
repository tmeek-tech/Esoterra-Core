package com.mcremix.ponder;

import com.mcremix.pile.FuelChannelBlock;
import com.mcremix.registry.ModPile;
import com.simibubi.create.AllItems;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;

import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.element.ElementLink;
import net.createmod.ponder.api.element.EntityElement;
import net.createmod.ponder.api.element.WorldSectionElement;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * Ponder scenes for the graphite pile (0.132.0, cards 103 to 115). fuel_channel/intro: the pile eight blocks a side the
 * quest book points to, built up a layer at a time, its channels in lines along z; a slug pushed in at the north end of
 * a middle line, which
 * shoves along, a spent slug dropping out of its south end into the chute there, down to a chest (the camera turned
 * round to see it); a neutron source
 * pushed into an empty line; what the goggles read; the pile running, its lines glowing blue from its middle out
 * (0.139.0), and the radiation; cadmium rods lowered into the shaft through its middle, the glow fading as it shuts
 * down; the boiler on its top. fuel_channel/fire: one line through a slab of graphite, the slug at its north end
 * catching fire and smoking out of the line's open ends, the fire creeping along it, then water at that end putting
 * the whole line out. The schematics are tools/gen_pile.py's; the camera looks from the north-west, so a line's north end faces it.
 */
public class PileScenes {
	public static void intro(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("fuel_channel", "Building a graphite pile");
		// the pile in the middle of the plate, a block of it free all round: the far end's chute stands on it
		scene.configureBasePlate(0, 0, 10);
		// a tall build, the rods standing over its top: small and low, so they're clear of the title
		scene.scaleSceneView(0.45f);
		scene.setSceneOffsetY(-2.5f);
		Scenery.showPlate(scene, util, "fuel_channel/intro");
		scene.idle(5);

		// up a layer at a time, the far end's chute and chest with them: on every other one, the lines. The texts point
		// well up the build, so their boxes keep clear of the buttons
		for (int y = 1; y <= 8; y++) {
			scene.world().showSection(util.select().fromTo(1, y, 1, 8, y, 9), Direction.DOWN);
			scene.idle(4);
			if (y == 2) {
				// a line, open on top until the next layer covers it
				scene.idle(10);
				scene.overlay().showOutline(PonderPalette.GREEN, "first line", util.select().fromTo(6, 2, 1, 6, 2, 8), 90);
				scene.overlay().showText(90)
					.attachKeyFrame()
					.text("A graphite pile is graphite with Fuel Channels through it. Channels end to end make a line")
					.pointAt(util.vector().topOf(util.grid().at(6, 2, 4)))
					.placeNearTarget();
				scene.idle(100);
			} else if (y == 3) {
				// the layer over the lines: graphite now above, below and beside each one
				scene.idle(6);
				scene.overlay().showText(80)
					.text("Each channel wants graphite on all four sides, to slow down the neutrons its slug gives off")
					.pointAt(util.vector().blockSurface(util.grid().at(6, 3, 1), Direction.NORTH))
					.placeNearTarget();
				scene.idle(90);
			}
		}
		scene.idle(10);
		scene.overlay().showText(90)
			.attachKeyFrame()
			.text("Eight blocks a side, with lines two blocks apart, it keeps a chain reaction going")
			.pointAt(util.vector().blockSurface(util.grid().at(6, 6, 1), Direction.NORTH))
			.placeNearTarget();
		scene.idle(100);

		// a slug pushed in at the middle line's north end shoves the line along, a spent one dropping out of its far end
		BlockPos front = util.grid().at(4, 4, 1);
		Vec3 face = util.vector().blockSurface(front, Direction.NORTH);
		scene.overlay().showControls(face, Pointing.RIGHT, 40).rightClick().withItem(ModPile.FUEL_SLUG.asStack());
		scene.idle(10);
		scene.overlay().showOutline(PonderPalette.GREEN, "line", util.select().fromTo(4, 4, 1, 4, 4, 8), 80);
		scene.overlay().showText(90)
			.attachKeyFrame()
			.text("Push a slug into the open end of a line, and it shoves the rest along")
			.pointAt(face)
			.placeNearTarget();
		scene.idle(100);
		scene.rotateCameraY(180);
		scene.idle(25);
		// the spent one goes into the chute against the far end, and falls past its window to the chest (Create's own
		// chute scene shows its items as falling item entities too)
		BlockPos last = util.grid().at(4, 4, 8), chute = util.grid().at(4, 4, 9);
		scene.world().modifyBlock(last, s -> s.setValue(FuelChannelBlock.LOAD, FuelChannelBlock.Load.SLUG), false);
		ElementLink<EntityElement> spent = scene.world().createItemEntity(util.vector().centerOf(chute),
			util.vector().of(0, -.05, 0), ModPile.SPENT_FUEL_SLUG.asStack());
		scene.idle(10);
		scene.overlay().showText(100)
			.text("The last one drops out of the far end, into whatever's there to catch it. A full line takes a push only once something in it is done")
			.pointAt(util.vector().blockSurface(chute, Direction.SOUTH))
			.placeNearTarget();
		scene.idle(10);
		scene.world().modifyEntity(spent, Entity::discard);
		scene.idle(100);
		scene.rotateCameraY(-180);
		scene.idle(25);

		// a source into an empty line starts it
		BlockPos sourceEnd = util.grid().at(4, 8, 1);
		Vec3 sourceFace = util.vector().blockSurface(sourceEnd, Direction.NORTH);
		scene.overlay().showControls(sourceFace, Pointing.RIGHT, 40).rightClick()
			.withItem(ModPile.RADIUM_BERYLLIUM_SOURCE.asStack());
		scene.idle(10);
		scene.world().modifyBlock(sourceEnd, s -> s.setValue(FuelChannelBlock.LOAD, FuelChannelBlock.Load.SOURCE), false);
		scene.overlay().showText(90)
			.attachKeyFrame()
			.text("A neutron source in a channel gets it going: radium or americium sealed with beryllium, or a speck of californium")
			.pointAt(sourceFace)
			.placeNearTarget();
		scene.idle(100);
		// the goggles over the top's near side, clear of the title
		Vec3 top = util.vector().topOf(util.grid().at(2, 8, 3));
		scene.overlay().showControls(top, Pointing.DOWN, 50).withItem(AllItems.GOGGLES.asStack());
		scene.overlay().showText(100)
			.colored(PonderPalette.GREEN)
			.text("Goggles say what the pile multiplies its neutrons by. Past 1, its power climbs until its own heat holds it back")
			.pointAt(top)
			.placeNearTarget();
		scene.idle(110);
		// it runs up: its lines glow, brightest at its middle
		for (double strength : new double[] { 0.25, 0.5, 1 }) {
			glow(scene, util, strength);
			scene.idle(12);
		}
		Vec3 middle = util.vector().blockSurface(util.grid().at(4, 4, 1), Direction.NORTH);
		scene.overlay().showText(100)
			.attachKeyFrame()
			.colored(PonderPalette.BLUE)
			.text("Running, its lines glow blue, brightest at its middle where the neutrons are thickest. A can hotter than 525 °C glows red, then orange")
			.pointAt(middle)
			.placeNearTarget();
		scene.idle(110);
		scene.overlay().showText(90)
			.colored(PonderPalette.RED)
			.text("A running pile is as radioactive as it is powerful, so wall it in")
			.pointAt(util.vector().blockSurface(util.grid().at(5, 5, 1), Direction.NORTH))
			.placeNearTarget();
		scene.idle(100);

		// the rods, lowered into the shaft through its middle
		Selection rods = util.select().fromTo(5, 9, 5, 5, 11, 5);
		ElementLink<WorldSectionElement> lowered = scene.world().showIndependentSection(rods, Direction.DOWN);
		scene.idle(15);
		scene.overlay().showText(90)
			.attachKeyFrame()
			.text("Control Rods drink neutrons. In a shaft through the pile they're worth most near its middle")
			.pointAt(util.vector().blockSurface(util.grid().at(5, 11, 5), Direction.WEST))
			.placeNearTarget();
		scene.idle(100);
		scene.world().moveSection(lowered, new Vec3(0, -3, 0), 40);
		scene.idle(20);
		// it shuts down, its glow fading
		for (double strength : new double[] { 0.5, 0.2, 0 }) {
			glow(scene, util, strength);
			scene.idle(10);
		}
		scene.overlay().showText(100)
			.text("Moved by a piston or a contraption, they count as they go. Gadolinium liquor poured into a shaft stops a pile dead")
			.pointAt(util.vector().topOf(util.grid().at(5, 8, 5)))
			.placeNearTarget();
		scene.idle(110);

		// the boiler on its top
		Selection boiler = util.select().fromTo(1, 9, 6, 3, 9, 8).add(util.select().position(2, 9, 5))
			.add(util.select().position(2, 9, 3));
		scene.world().showSection(boiler, Direction.DOWN);
		scene.idle(15);
		scene.overlay().showText(110)
			.attachKeyFrame()
			.text("Boilers on its top take its graphite's heat: passively from 100 °C, like a fed Blaze Burner from 200 °C, and a superheated one from 400 °C")
			.pointAt(util.vector().blockSurface(util.grid().at(1, 9, 7), Direction.WEST))
			.placeNearTarget();
		scene.idle(120);
		scene.markAsFinished();
	}

	/**
	 * The intro pile's lines (x and y even, z 1 to 8) glowing as a pile running at {@code strength} of full power would:
	 * by its flux, a cosine across each way from its middle, so its middle glows brightest and its corners faintest.
	 */
	private static void glow(CreateSceneBuilder scene, SceneBuildingUtil util, double strength) {
		for (int x = 2; x <= 8; x += 2)
			for (int y = 2; y <= 8; y += 2)
				for (int z = 1; z <= 8; z++) {
					double flux = strength * across(x) * across(y) * across(z);
					int glow = flux >= 0.4 ? 3 : flux >= 0.2 ? 2 : flux >= 0.05 ? 1 : 0;
					scene.world().modifyBlock(util.grid().at(x, y, z),
						s -> s.hasProperty(FuelChannelBlock.GLOW) ? s.setValue(FuelChannelBlock.GLOW, glow) : s, false);
				}
	}

	/** The flux's shape across the eight-block pile: 1 at its middle, falling off toward its faces. */
	private static double across(int at) {
		return Math.cos(Math.PI * (at - 4.5) / 10);
	}

	public static void fire(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("fuel_channel_fire", "Putting out a pile fire");
		scene.configureBasePlate(0, 0, 7);
		// a little small, so the slab's far top corner stays on screen
		scene.scaleSceneView(0.9f);
		Scenery.showPlate(scene, util, "fuel_channel/fire");
		scene.idle(5);
		scene.world().showSection(util.select().fromTo(2, 1, 1, 4, 3, 5), Direction.DOWN);
		scene.idle(15);

		BlockPos front = util.grid().at(3, 2, 1), back = util.grid().at(3, 2, 5);
		Vec3 face = util.vector().blockSurface(front, Direction.NORTH);
		scene.overlay().showText(90)
			.attachKeyFrame()
			.text("A slug's can gives way if it's kept too hot: an aluminium one past 400 °C, a zirconium one past 1,200 °C")
			.pointAt(face)
			.placeNearTarget();
		scene.idle(100);

		// the slug at its front end catches, and the line smokes out of both ends
		burn(scene, front, true);
		scene.effects().emitParticles(face,
			scene.effects().simpleParticleEmitter(ParticleTypes.LARGE_SMOKE, new Vec3(0, .04, -.05)), 2, 200);
		scene.effects().emitParticles(util.vector().blockSurface(back, Direction.SOUTH),
			scene.effects().simpleParticleEmitter(ParticleTypes.LARGE_SMOKE, new Vec3(0, .04, .05)), 2, 200);
		scene.idle(10);
		scene.overlay().showText(100)
			.attachKeyFrame()
			.colored(PonderPalette.RED)
			.text("Its uranium catches fire, and the line smokes radioactive fallout out of its open ends")
			.pointAt(face)
			.placeNearTarget();
		scene.idle(110);
		burn(scene, util.grid().at(3, 2, 2), true);
		scene.idle(15);
		burn(scene, util.grid().at(3, 2, 3), true);
		scene.idle(10);
		scene.overlay().showText(90)
			.colored(PonderPalette.RED)
			.text("Once the graphite's past 250 °C, the fire creeps along the line and into the lines beside it")
			.pointAt(util.vector().topOf(util.grid().at(3, 3, 3)))
			.placeNearTarget();
		scene.idle(100);

		// water at an end puts the whole line out
		scene.overlay().showControls(face, Pointing.RIGHT, 40).rightClick().withItem(new ItemStack(Items.WATER_BUCKET));
		scene.idle(10);
		BlockPos water = util.grid().at(3, 2, 0);
		scene.world().setBlock(water, Blocks.WATER.defaultBlockState(), false);
		scene.idle(5);
		for (int z = 1; z <= 5; z++)
			burn(scene, util.grid().at(3, 2, z), false);
		for (int z = 1; z <= 5; z++)
			scene.effects().emitParticles(util.vector().topOf(util.grid().at(3, 3, z)),
				scene.effects().simpleParticleEmitter(ParticleTypes.CLOUD, new Vec3(0, .06, 0)), 3, 6);
		scene.overlay().showText(100)
			.attachKeyFrame()
			.colored(PonderPalette.GREEN)
			.text("Water at either end puts the whole line out. Push the burnt slugs through, and dissolve them like spent ones")
			.pointAt(face)
			.placeNearTarget();
		scene.idle(110);
		scene.markAsFinished();
	}

	/** Sets the channel at {@code pos} alight or puts it out; the one at the line's north end licks flames out of it. */
	private static void burn(CreateSceneBuilder scene, BlockPos pos, boolean burning) {
		scene.world().modifyBlock(pos, s -> s.setValue(FuelChannelBlock.BURNING, burning), false);
		if (burning && pos.getZ() == 1)
			scene.effects().emitParticles(Vec3.atCenterOf(pos).add(0, 0, -.6),
				scene.effects().simpleParticleEmitter(ParticleTypes.FLAME, new Vec3(0, .01, -.02)), 1, 200);
	}
}
