package com.mcremix.ponder;

import com.mcremix.fluids.Chemical;
import com.mcremix.rareearths.SeparationCellBlockEntity;
import com.mcremix.registry.ModFluids;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.kinetics.mixer.MechanicalMixerBlockEntity;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;

import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;

/**
 * Ponder scene for the separation bank (0.129.0, cards 71 to 74): five Separation Cells in a row, a Mechanical Mixer
 * turning over each, filled with extractant; light rare earth liquor poured in at the near end parts along the row
 * into gadolinium, samarium and neodymium, each at its own cell, while the praseodymium and lanthanum a bank of 12
 * would catch are lost off the far end; then what each outlet gathered. The row runs along z, from the near corner
 * away to the right, so its far end stands clear of the title. A Ponder level is a client's, where no bank ever runs a pass, so the
 * scene sets the cells itself ({@link SeparationCellBlockEntity#showInPonder}). The schematic is gen_rare_earths.py's
 * separation_cell/intro.
 */
public class SeparationScenes {
	/** The cells along z, at x 2 and y 1: the liquor goes in at the first. */
	private static final int FIRST = 1, LAST = 5;

	public static void intro(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("separation_cell", "Parting the rare earths in a separation bank");
		scene.configureBasePlate(0, 0, 7);
		scene.scaleSceneView(0.8f);
		Scenery.showPlate(scene, util, "separation_cell/intro");
		scene.idle(5);

		for (int z = FIRST; z <= LAST; z++) {
			scene.world().showSection(util.select().position(cell(util, z)), Direction.DOWN);
			scene.idle(4);
		}
		scene.idle(10);
		scene.overlay().showText(90)
			.attachKeyFrame()
			.text("Rare earths are so alike that no single step parts them. A bank of Separation Cells repeats one step cell after cell, up to 32 in a row")
			.pointAt(util.vector().blockSurface(cell(util, 3), Direction.WEST))
			.placeNearTarget();
		scene.idle(100);

		scene.world().showSection(util.select().fromTo(2, 3, FIRST, 2, 3, LAST), Direction.DOWN);
		scene.idle(10);
		scene.world().showSection(util.select().fromTo(2, 1, 0, 2, 3, 0), Direction.DOWN);
		scene.idle(15);
		spin(scene, util, 64);
		scene.overlay().showText(90)
			.attachKeyFrame()
			.text("Every cell needs a turning Mechanical Mixer two blocks over it. Mixers mesh like cogs, so a cogwheel beside the first turns the whole row")
			.pointAt(util.vector().blockSurface(util.grid().at(2, 3, 0), Direction.WEST))
			.placeNearTarget();
		scene.idle(100);

		scene.overlay().showControls(util.vector().topOf(cell(util, 2)), Pointing.DOWN, 40).rightClick()
			.withItem(new ItemStack(ModFluids.chemical(Chemical.EXTRACTANT).bucket().get()));
		scene.idle(10);
		for (int solvent = 50; solvent <= SeparationCellBlockEntity.SOLVENT; solvent += 50) {
			for (int z = FIRST; z <= LAST; z++)
				show(scene, util, z, FluidStack.EMPTY, solvent, FluidStack.EMPTY);
			scene.idle(4);
		}
		scene.overlay().showText(100)
			.attachKeyFrame()
			.text("Fill the cells with Extractant, naphthenic acid in kerosene. It floats on top and stays, but for a millibucket lost each bucket of liquor run")
			.pointAt(util.vector().topOf(cell(util, 2)))
			.placeNearTarget();
		scene.idle(110);

		// poured in at the near end: cell 1 is at z 1, cell 5 at z 5
		BlockPos end = cell(util, FIRST);
		scene.overlay().showControls(util.vector().topOf(end), Pointing.DOWN, 40).rightClick()
			.withItem(new ItemStack(ModFluids.chemical(Chemical.LIGHT_RARE_EARTH_LIQUOR).bucket().get()));
		scene.idle(15);
		for (int z = FIRST; z <= LAST; z++)
			scene.world().modifyBlockEntity(util.grid().at(2, 3, z), MechanicalMixerBlockEntity.class,
				MechanicalMixerBlockEntity::startProcessingBasin);
		// the light liquor's first five cells: gadolinium out at cell 1, samarium at 3, neodymium at 5
		Chemical[] bands = { Chemical.GADOLINIUM_LIQUOR, Chemical.SAMARIUM_LIQUOR, Chemical.SAMARIUM_LIQUOR,
			Chemical.NEODYMIUM_LIQUOR, Chemical.NEODYMIUM_LIQUOR };
		for (int n = 1; n <= bands.length; n++) {
			show(scene, util, n, bands[n - 1].stack(1), SeparationCellBlockEntity.SOLVENT, FluidStack.EMPTY);
			scene.idle(5);
		}
		scene.overlay().showText(110)
			.attachKeyFrame()
			.text("Pour a liquor in at either end. Each pass parts it along the row, one element to each stretch, the one the extractant grabs first nearest that end")
			.pointAt(util.vector().topOf(end))
			.placeNearTarget();
		scene.idle(120);

		scene.overlay().showText(100)
			.attachKeyFrame()
			.colored(PonderPalette.RED)
			.text("Too short a bank loses the rest. Light rare earth liquor wants 12 cells: here its praseodymium and lanthanum leave with the spent liquor")
			.pointAt(util.vector().blockSurface(cell(util, LAST), Direction.WEST))
			.placeNearTarget();
		scene.idle(110);

		// the liquor run dry: the bands gone, what each outlet gathered left in its cell
		spin(scene, util, 0);
		show(scene, util, 1, FluidStack.EMPTY, 249, Chemical.GADOLINIUM_LIQUOR.stack(200));
		show(scene, util, 2, FluidStack.EMPTY, 249, FluidStack.EMPTY);
		show(scene, util, 3, FluidStack.EMPTY, 249, Chemical.SAMARIUM_LIQUOR.stack(300));
		show(scene, util, 4, FluidStack.EMPTY, 249, FluidStack.EMPTY);
		show(scene, util, 5, FluidStack.EMPTY, 249, Chemical.NEODYMIUM_LIQUOR.stack(750));
		scene.idle(10);
		scene.overlay().showControls(util.vector().topOf(cell(util, 3)), Pointing.DOWN, 60)
			.withItem(AllItems.GOGGLES.asStack());
		scene.overlay().showText(110)
			.attachKeyFrame()
			.colored(PonderPalette.GREEN)
			.text("Each element's liquor waits in its own cell until a pipe draws it off. Goggles on a cell show what it gives")
			.pointAt(util.vector().blockSurface(cell(util, 3), Direction.WEST))
			.placeNearTarget();
		scene.idle(120);
		scene.markAsFinished();
	}

	/** The cell at {@code z}, cell {@code z} counted from the end the liquor goes in at. */
	private static BlockPos cell(SceneBuildingUtil util, int z) {
		return util.grid().at(2, 1, z);
	}

	/** Sets the cell at {@code z}'s band, solvent and outlet. */
	private static void show(CreateSceneBuilder scene, SceneBuildingUtil util, int z, FluidStack band, int solvent,
		FluidStack outlet) {
		scene.world().modifyBlockEntity(cell(util, z), SeparationCellBlockEntity.class,
			be -> be.showInPonder(band, solvent, outlet));
	}

	/**
	 * Turns the motor, its shaft and the cogwheel, and the mixers, which mesh as cogs and so turn each the other way to
	 * the one before, the first the other way to the cogwheel.
	 */
	private static void spin(CreateSceneBuilder scene, SceneBuildingUtil util, float rpm) {
		scene.world().setKineticSpeed(util.select().fromTo(2, 1, 0, 2, 3, 0), rpm);
		for (int z = FIRST; z <= LAST; z++)
			scene.world().setKineticSpeed(util.select().position(2, 3, z), (z - FIRST) % 2 == 0 ? -rpm : rpm);
	}
}
