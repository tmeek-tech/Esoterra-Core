package com.mcremix.ponder;

import com.mcremix.registry.ModUv;
import com.mcremix.uv.UvLampBlock;
import com.mcremix.uv.UvLampBlockEntity;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;

import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;

/**
 * Ponder scene for the UV Lamp (0.158.0): a cave wall of plain deepslate with a little white marble in it, a lamp set
 * down before it, the scene gone dark and the lamp switched on, and what was in the wall all along: scheelite, powellite,
 * willemite and a crust of autunite, each glowing in its own colour, and the marble red. Then glass shown to stop the
 * light, and the switch. The schematic is tools/gen_uv.py's uv_lamp/intro. The lamp draws its own light, and the dark
 * round it ({@code client.uv.UvLampRenderer}).
 */
public class UvScenes {
	public static void intro(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("uv_lamp", "Finding ores with ultraviolet");
		scene.configureBasePlate(0, 0, 5);
		BlockPos lamp = util.grid().at(2, 1, 0), glass = util.grid().at(2, 1, 2);
		BlockPos scheelite = util.grid().at(2, 2, 4), powellite = util.grid().at(2, 1, 4);
		BlockPos willemite = util.grid().at(3, 1, 4), crust = util.grid().at(1, 1, 3);
		scene.world().setBlock(glass, Blocks.AIR.defaultBlockState(), false);
		Scenery.showPlate(scene, util, "uv_lamp/intro");
		scene.idle(5);

		// and the place in front of it that the glass comes into
		Selection wall = util.select().fromTo(0, 1, 4, 4, 3, 4).add(util.select().position(glass));
		scene.world().showSection(wall, Direction.DOWN);
		scene.idle(5);
		scene.world().showSection(util.select().fromTo(0, 1, 3, 1, 2, 3), Direction.SOUTH);
		scene.idle(15);
		scene.overlay().showText(80)
			.attachKeyFrame()
			.text("Not every ore looks like one. This wall holds four metals, and two of them are hiding")
			.pointAt(util.vector().blockSurface(scheelite, Direction.NORTH))
			.placeNearTarget();
		scene.idle(90);

		scene.world().showSection(util.select().position(lamp), Direction.DOWN);
		scene.idle(15);
		scene.world().modifyBlockEntity(lamp, UvLampBlockEntity.class, be -> be.sceneDark = true);
		scene.overlay().showText(70)
			.attachKeyFrame()
			.text("Go looking in the dark: daylight and torches drown a glow")
			.pointAt(util.vector().blockSurface(scheelite, Direction.NORTH))
			.placeNearTarget();
		scene.idle(80);
		scene.overlay().showControls(util.vector().topOf(lamp), Pointing.DOWN, 30).rightClick();
		scene.idle(10);
		light(scene, lamp, true);
		scene.overlay().showText(100)
			.attachKeyFrame()
			.text("A UV Lamp shines ultraviolet. You can't see it, but some minerals soak it up and give it back as light you can")
			.pointAt(util.vector().centerOf(lamp))
			.placeNearTarget();
		scene.idle(110);
		scene.overlay().showText(90)
			.attachKeyFrame()
			.colored(PonderPalette.BLUE)
			.text("Scheelite, an ore of tungsten, glows blue-white. In daylight it's just more deepslate")
			.pointAt(util.vector().blockSurface(scheelite, Direction.NORTH))
			.placeNearTarget();
		scene.idle(100);
		scene.overlay().showText(80)
			.text("Powellite, an ore of molybdenum, hides the same way and glows yellow")
			.pointAt(util.vector().blockSurface(powellite, Direction.NORTH))
			.placeNearTarget();
		scene.idle(90);
		scene.overlay().showText(80)
			.colored(PonderPalette.RED)
			.text("Willemite, an ore of zinc, glows green, and the calcite it lies in glows red")
			.pointAt(util.vector().blockSurface(willemite, Direction.NORTH))
			.placeNearTarget();
		scene.idle(90);
		scene.overlay().showText(90)
			.attachKeyFrame()
			.colored(PonderPalette.GREEN)
			.text("Autunite glows brightest of all. It crusts cave walls near uranium, so follow it to the vein")
			.pointAt(util.vector().blockSurface(crust, Direction.SOUTH))
			.placeNearTarget();
		scene.idle(100);

		scene.world().setBlock(glass, Blocks.GLASS.defaultBlockState(), true);
		scene.idle(10);
		scene.overlay().showText(80)
			.attachKeyFrame()
			.text("Anything solid stops ultraviolet, even glass")
			.pointAt(util.vector().blockSurface(glass, Direction.WEST))
			.placeNearTarget();
		scene.idle(90);
		scene.world().setBlock(glass, Blocks.AIR.defaultBlockState(), true);
		scene.idle(20);

		scene.overlay().showText(100)
			.attachKeyFrame()
			.text("Held, the lamp shines wherever you look. Sneak to set it down on a floor, wall or ceiling, where redstone can switch it too")
			.pointAt(util.vector().centerOf(lamp))
			.placeNearTarget();
		scene.idle(110);
		scene.markAsFinished();
	}

	/** Switches a lamp. A Ponder level does not tell a block's entity that its block has changed. */
	@SuppressWarnings("deprecation")
	private static void light(CreateSceneBuilder scene, BlockPos lamp, boolean lit) {
		scene.world().modifyBlock(lamp, state -> state.setValue(UvLampBlock.LIT, lit), false);
		scene.world().modifyBlockEntity(lamp, UvLampBlockEntity.class,
			be -> be.setBlockState(ModUv.UV_LAMP.getDefaultState().setValue(UvLampBlock.FACING, Direction.SOUTH)
				.setValue(UvLampBlock.LIT, lit)));
	}
}
