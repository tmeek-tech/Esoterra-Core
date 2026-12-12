package com.mcremix.ponder;

import com.mcremix.gaslamp.GasLampBlock;
import com.mcremix.registry.ModRareEarthUses;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;

import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.phys.Vec3;

/**
 * Ponder scene for the Gas Lamp (0.130.0, cards 86 to 88): a brass gas pipe up a post to a lamp standing on it, and
 * along an arm to a second hanging under its end; both lit bare, then a mantle put on the standing one, its cloth
 * burning off in a puff of smoke to the ash that glows white, brighter than the bare flame beside it; and a lever under
 * the hanging one shutting its gas. The schematic is tools/gen_rare_earth_uses.py's gas_lamp/intro. A Ponder level
 * burns no gas, so the scene lights the lamps itself.
 */
public class GasLampScenes {
	public static void intro(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("gas_lamp", "Lighting the streets with gas");
		scene.configureBasePlate(0, 0, 5);
		scene.scaleSceneView(0.9f);
		// lowered half a block, so the standing lamp and a hand over it clear the top of the screen
		scene.setSceneOffsetY(-0.5f);
		Scenery.showPlate(scene, util, "gas_lamp/intro");
		scene.idle(5);

		scene.world().showSection(util.select().fromTo(2, 1, 0, 2, 1, 2), Direction.DOWN);
		scene.idle(5);
		scene.world().showSection(util.select().fromTo(2, 2, 2, 2, 3, 2), Direction.DOWN);
		scene.idle(5);
		scene.world().showSection(util.select().fromTo(0, 3, 2, 1, 3, 2), Direction.EAST);
		scene.idle(10);
		BlockPos standing = util.grid().at(2, 4, 2), hanging = util.grid().at(0, 2, 2), lever = util.grid().at(0, 1, 2);
		scene.world().showSection(util.select().position(standing), Direction.DOWN);
		scene.idle(5);
		scene.world().showSection(util.select().position(hanging), Direction.DOWN);
		scene.idle(15);
		scene.overlay().showText(90)
			.attachKeyFrame()
			.text("A Gas Lamp stands on a pipe or a block, or hangs under one, like a lantern")
			.pointAt(util.vector().blockSurface(standing, Direction.WEST))
			.placeNearTarget();
		scene.idle(100);
		scene.overlay().showText(110)
			.attachKeyFrame()
			.text("Pipe it a gas that burns clean: fuel gas, methane, hydrogen or ethylene. It burns a millibucket every 20 seconds")
			.pointAt(util.vector().topOf(util.grid().at(2, 1, 0)))
			.placeNearTarget();
		scene.idle(120);

		lamp(scene, standing, true, GasLampBlock.Mantle.NONE);
		lamp(scene, hanging, true, GasLampBlock.Mantle.NONE);
		scene.overlay().showText(80)
			.text("Bare, its flame gives a weak yellow light")
			.pointAt(util.vector().centerOf(hanging))
			.placeNearTarget();
		scene.idle(90);

		scene.overlay().showControls(util.vector().topOf(standing), Pointing.DOWN, 40).rightClick()
			.withItem(ModRareEarthUses.GAS_MANTLE.asStack());
		scene.idle(10);
		lamp(scene, standing, true, GasLampBlock.Mantle.NEW);
		Vec3 vent = util.vector().of(2.5, 5.05, 2.5);
		scene.effects().emitParticles(vent,
			scene.effects().simpleParticleEmitter(ParticleTypes.SMOKE, new Vec3(0, .04, 0)), 2, 40);
		scene.overlay().showText(110)
			.attachKeyFrame()
			.text("Right-click a Gas Mantle onto its burner: a stocking soaked in thorium. The first time it lights, the cloth burns away")
			.pointAt(util.vector().centerOf(standing))
			.placeNearTarget();
		scene.idle(45);
		lamp(scene, standing, true, GasLampBlock.Mantle.ASH);
		scene.idle(75);

		scene.overlay().showText(110)
			.attachKeyFrame()
			.colored(PonderPalette.GREEN)
			.text("What it leaves is a mesh of thoria ash that glows white in the flame, as bright as a lantern")
			.pointAt(util.vector().centerOf(standing))
			.placeNearTarget();
		scene.idle(120);
		scene.overlay().showText(100)
			.colored(PonderPalette.RED)
			.text("The ash is so fragile that breaking the lamp loses it. A mantle not yet lit comes back with the lamp")
			.pointAt(util.vector().centerOf(standing))
			.placeNearTarget();
		scene.idle(110);

		scene.world().showSection(util.select().position(lever), Direction.DOWN);
		scene.idle(15);
		scene.world().toggleRedstonePower(util.select().position(lever));
		scene.effects().indicateRedstone(lever);
		lamp(scene, hanging, false, GasLampBlock.Mantle.NONE);
		scene.overlay().showText(80)
			.attachKeyFrame()
			.text("A redstone signal shuts its gas off")
			.pointAt(util.vector().blockSurface(lever, Direction.WEST))
			.placeNearTarget();
		scene.idle(90);
		scene.markAsFinished();
	}

	/** Sets a lamp lit or not, and its mantle. */
	private static void lamp(CreateSceneBuilder scene, BlockPos lamp, boolean lit, GasLampBlock.Mantle mantle) {
		scene.world().modifyBlock(lamp, state -> state.setValue(GasLampBlock.LIT, lit).setValue(GasLampBlock.MANTLE,
			mantle), false);
	}
}
