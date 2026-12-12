package com.mcremix.ponder;

import org.patryk3211.powergrid.electricity.electromagnet.ElectromagnetBlockEntity;
import org.patryk3211.powergrid.electricity.electromagnet.MagnetizingBehaviour;

import com.mcremix.magnets.FieldMagnetBlock;
import com.mcremix.registry.ModRareEarthUses;
import com.simibubi.create.AllItems;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;

import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;

/**
 * Ponder scene for the field magnets (0.130.0, cards 79 to 81): a Power Grid generator whose rotors have neodymium
 * field magnets round them in place of windings, spun up by a motor; how heat weakens a magnet, for a while or for
 * good; and an Electromagnet magnetizing a new one on a depot. The schematic is tools/gen_rare_earth_uses.py's
 * field_magnet/intro. A Ponder level runs no circuit, so the scene tells what the generator makes. Its numbers are
 * MagnetKind's limits and StrongField's current, written out, as tools/gen_assets.py reads each text as one string.
 */
public class FieldMagnetScenes {
	public static void intro(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("field_magnet", "Building a generator on rare-earth magnets");
		scene.configureBasePlate(0, 0, 7);
		scene.scaleSceneView(0.9f);
		Scenery.showPlate(scene, util, "field_magnet/intro");
		scene.idle(5);

		// the generator: its casings, then the commutator, the two rotors, the clutch and the motor
		scene.world().showSection(util.select().position(1, 1, 3).add(util.select().fromTo(4, 1, 3, 5, 1, 3)),
			Direction.DOWN);
		scene.idle(5);
		scene.world().showSection(util.select().fromTo(1, 2, 3, 5, 2, 3), Direction.DOWN);
		scene.idle(15);
		BlockPos rotor = util.grid().at(2, 2, 3);
		scene.overlay().showText(90)
			.attachKeyFrame()
			.text("A generator's rotors need a magnetic field round them. Windings give one, but spend current on it")
			.pointAt(util.vector().blockSurface(rotor, Direction.NORTH))
			.placeNearTarget();
		scene.idle(100);

		scene.world().showSection(util.select().fromTo(2, 1, 3, 3, 1, 3), Direction.SOUTH);
		scene.idle(5);
		scene.world().showSection(util.select().fromTo(2, 3, 3, 3, 3, 3), Direction.DOWN);
		scene.idle(5);
		scene.world().showSection(util.select().fromTo(2, 2, 4, 3, 2, 4), Direction.NORTH);
		scene.idle(15);
		scene.overlay().showText(110)
			.attachKeyFrame()
			.text("Field Magnets give one for nothing. Set them round the rotors in place of windings, faces toward them: each side of a rotor gives a quarter of its field")
			.pointAt(util.vector().blockSurface(util.grid().at(2, 3, 3), Direction.NORTH))
			.placeNearTarget();
		scene.idle(120);

		Selection drive = util.select().fromTo(4, 2, 3, 5, 2, 3);
		scene.world().setKineticSpeed(drive, 64);
		scene.effects().rotationSpeedIndicator(util.grid().at(5, 2, 3));
		scene.overlay().showText(100)
			.attachKeyFrame()
			.colored(PonderPalette.GREEN)
			.text("A rare-earth magnet's field is stronger than any winding's, and there is nothing to switch on: its voltage follows its speed alone")
			.pointAt(util.vector().blockSurface(rotor, Direction.NORTH))
			.placeNearTarget();
		scene.idle(110);

		BlockPos magnet = util.grid().at(3, 3, 3);
		scene.overlay().showText(110)
			.attachKeyFrame()
			.colored(PonderPalette.RED)
			.text("Heat weakens a magnet: its rotor's current warms it, and so does anything hot beside it. Cooled, it comes back")
			.pointAt(util.vector().blockSurface(magnet, Direction.NORTH))
			.placeNearTarget();
		scene.idle(120);
		scene.overlay().showText(110)
			.colored(PonderPalette.RED)
			.text("Past its limit, what it loses stays lost: 80 °C for neodymium, 180 °C with dysprosium, 300 °C for samarium-cobalt")
			.pointAt(util.vector().blockSurface(magnet, Direction.NORTH))
			.placeNearTarget();
		scene.idle(120);
		scene.overlay().showControls(util.vector().topOf(magnet), Pointing.DOWN, 60)
			.withItem(AllItems.GOGGLES.asStack());
		scene.overlay().showText(80)
			.text("Goggles on a magnet show its field, how magnetized it is and how hot")
			.pointAt(util.vector().topOf(magnet))
			.placeNearTarget();
		scene.idle(90);

		// magnetizing: a new magnet on a depot under an Electromagnet
		scene.world().setKineticSpeed(drive, 0);
		BlockPos depot = util.grid().at(5, 1, 1);
		BlockPos electromagnet = util.grid().at(5, 3, 1);
		scene.world().showSection(util.select().fromTo(6, 1, 1, 6, 3, 1).add(util.select().position(depot)),
			Direction.DOWN);
		scene.idle(5);
		scene.world().showSection(util.select().position(electromagnet), Direction.DOWN);
		scene.idle(10);
		ItemStack fresh = FieldMagnetBlock.setMagnetization(ModRareEarthUses.NEODYMIUM_FIELD_MAGNET.asStack(), 0);
		scene.world().createItemOnBeltLike(depot, Direction.NORTH, fresh);
		scene.idle(10);
		scene.overlay().showText(110)
			.attachKeyFrame()
			.text("Fresh from the Sintering Clamp a magnet has no field yet, nor has one spent by heat. Magnetize it under an Electromagnet")
			.pointAt(util.vector().blockSurface(depot, Direction.WEST))
			.placeNearTarget();
		scene.idle(60);
		scene.world().modifyBlockEntity(electromagnet, ElectromagnetBlockEntity.class, be -> be.getMagnetizingBehaviour()
			.start(MagnetizingBehaviour.Mode.BELT, util.vector().of(5.5, 1 + 13 / 16f, 1.5)));
		scene.idle(50);
		scene.world().removeItemsFromBelt(depot);
		scene.world().createItemOnBeltLike(depot, Direction.UP, ModRareEarthUses.NEODYMIUM_FIELD_MAGNET.asStack());
		scene.overlay().showText(100)
			.colored(PonderPalette.RED)
			.text("It takes a strong field: the Electromagnet must draw 5 A or more, twice what it needs for anything else")
			.pointAt(util.vector().blockSurface(electromagnet, Direction.WEST))
			.placeNearTarget();
		scene.idle(110);
		scene.markAsFinished();
	}
}
