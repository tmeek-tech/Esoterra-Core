package com.mcremix.ponder;

import com.mcremix.hardmetals.SinteringClampBlock;
import com.mcremix.registry.ModHardMetals;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;

import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * Ponder scene for the Sintering Clamp (0.127.0, card 56's pick): a pressed tungsten bar clamped in its jaws, glowing
 * quietly with too little power through it, then sparking as it sinters with enough, as the block itself shows the two;
 * the bar sintered, and taken out by hand. A Ponder level runs no circuit, so the scene sets the clamp's look itself.
 * The schematic is tools/gen_hard_metals.py's sintering_clamp/intro, a plate three blocks across drawn close in.
 */
public class SinteringScenes {
	public static void intro(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("sintering_clamp", "Sintering bars of tungsten and molybdenum");
		scene.configureBasePlate(0, 0, 3);
		scene.scaleSceneView(1.5f);
		Scenery.showPlate(scene, util, "sintering_clamp/intro");
		scene.idle(5);

		BlockPos clamp = util.grid().at(1, 1, 1);
		scene.world().showSection(util.select().position(clamp), Direction.DOWN);
		scene.idle(15);
		scene.overlay().showText(100)
			.attachKeyFrame()
			.text("Tungsten and molybdenum melt hotter than any furnace gets. Pressed into bars, their powder is welded together from within by a heavy current")
			.pointAt(util.vector().blockSurface(clamp, Direction.NORTH))
			.placeNearTarget();
		scene.idle(110);

		scene.overlay().showControls(util.vector().topOf(clamp), Pointing.DOWN, 50)
			.rightClick().withItem(new ItemStack(ModHardMetals.PRESSED_TUNGSTEN_BAR.get()));
		scene.idle(10);
		scene.world().modifyBlock(clamp, state -> state.setValue(SinteringClampBlock.BAR, SinteringClampBlock.Bar.PRESSED),
			false);
		scene.overlay().showText(90)
			.text("Clamp a pressed bar in its jaws. Funnels, chutes and hoppers load it too, and take out only finished bars")
			.pointAt(util.vector().centerOf(clamp))
			.placeNearTarget();
		scene.idle(100);

		// the west jaw's terminal, and the bar between the jaws
		Vec3 terminal = util.vector().of(1 + 3 / 16f, 1 + 12 / 16f, 1.5);
		Vec3 bar = util.vector().of(1.5, 1 + 7 / 16f, 1.5);
		scene.overlay().showText(80)
			.attachKeyFrame()
			.text("Wire its two terminals across a supply, as you would a heater: the bar is the circuit")
			.pointAt(terminal)
			.placeNearTarget();
		scene.idle(30);
		scene.world().modifyBlock(clamp, state -> state.setValue(SinteringClampBlock.LIT, true), false);
		scene.idle(60);

		// lit and quiet: too little power, as the block shows it (its sparks come only while it sinters)
		scene.overlay().showText(90)
			.colored(PonderPalette.RED)
			.text("Under 2 kW through a tungsten bar, or 1 kW through molybdenum, it only glows: its heat leaks away as fast as it comes")
			.pointAt(bar)
			.placeNearTarget();
		scene.idle(100);

		scene.overlay().showText(90)
			.attachKeyFrame()
			.text("With enough, it spits sparks as its grains weld: 120 kJ for tungsten, a minute at 2 kW")
			.pointAt(bar)
			.placeNearTarget();
		scene.effects().emitParticles(bar,
			scene.effects().simpleParticleEmitter(ParticleTypes.ELECTRIC_SPARK, new Vec3(0, .05, 0)), 2, 90);
		scene.idle(100);

		scene.effects().emitParticles(bar,
			scene.effects().simpleParticleEmitter(ParticleTypes.ELECTRIC_SPARK, new Vec3(0, .08, 0)), 10, 1);
		scene.world().modifyBlock(clamp, state -> state.setValue(SinteringClampBlock.BAR, SinteringClampBlock.Bar.SINTERED)
			.setValue(SinteringClampBlock.LIT, false), false);
		scene.overlay().showText(80)
			.colored(PonderPalette.GREEN)
			.text("Then it is one solid bar, ready for the coil winder to draw into filaments")
			.pointAt(bar)
			.placeNearTarget();
		scene.idle(90);

		scene.overlay().showControls(util.vector().topOf(clamp), Pointing.DOWN, 40).rightClick();
		scene.idle(10);
		scene.world().modifyBlock(clamp, state -> state.setValue(SinteringClampBlock.BAR, SinteringClampBlock.Bar.NONE),
			false);
		scene.overlay().showText(80)
			.text("An empty hand takes out whatever is clamped. A bar taken out half done starts over")
			.pointAt(util.vector().centerOf(clamp))
			.placeNearTarget();
		scene.idle(90);
		scene.markAsFinished();
	}
}
