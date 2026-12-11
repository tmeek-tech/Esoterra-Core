package com.mcremix.ponder;

import com.mcremix.registry.ModItems;
import com.mcremix.registry.ModRefinery;
import com.mcremix.thermite.ThermiteCrucibleBlock;
import com.mcremix.thermite.ThermiteCrucibleBlock.Fill;
import com.mcremix.thermite.ThermiteCrucibleBlockEntity;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;

import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.items.ItemStackHandler;

/**
 * Ponder scene for the Thermite Crucible (0.124.0): four charges of vanadium thermite go in, a magnesium ribbon is
 * stuck in them and lit, they burn in a shower of sparks that sets the hay bale nearby alight, glow as they cool, and
 * leave four vanadium buttons and four alumina. A Ponder level is a client's, so the crucible's own clock never runs
 * here: the scene sets what it holds a step at a time, and its client tick throws the sparks and smoke for each step.
 */
public class ThermiteScenes {
	public static void intro(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("thermite_crucible", "Burning thermite in a Thermite Crucible");
		scene.configureBasePlate(0, 0, 5);
		// the crucible is small on a five-block plate: closer in, so what fills it shows
		scene.scaleSceneView(1.4f);
		Scenery.showPlate(scene, util, "thermite/intro");
		scene.idle(5);

		BlockPos pos = util.grid().at(2, 1, 2);
		Selection crucible = util.select().position(pos);
		Vec3 mouth = util.vector().of(2.5, 1 + ThermiteCrucibleBlock.fillTop(4), 2.5);
		BlockPos hay = util.grid().at(4, 1, 1);

		// the air over the hay goes in with the crucible, so the fire set there later is drawn (a block set where no
		// section is shown never is: the hay's fire didn't show until the first look in the game)
		scene.world().showSection(crucible.add(util.select().position(hay.above())), Direction.DOWN);
		scene.idle(20);
		scene.overlay().showText(80)
			.attachKeyFrame()
			.text("A Thermite Crucible takes up to four charges of thermite: a metal's oxide stirred with aluminium powder")
			.pointAt(util.vector().blockSurface(pos, Direction.WEST))
			.placeNearTarget();
		scene.idle(30);
		ItemStack thermite = ModRefinery.VANADIUM_THERMITE.asStack();
		for (int level = 1; level <= ThermiteCrucibleBlock.HOLDS; level++) {
			scene.overlay().showControls(util.vector().topOf(pos), Pointing.DOWN, 8).rightClick().withItem(thermite);
			fill(scene, pos, Fill.CHARGE, level, false);
			charges(scene, crucible, level, false);
			scene.idle(10);
		}
		scene.idle(20);

		scene.overlay().showText(80)
			.attachKeyFrame()
			.text("A spark won't light it, and nor will a torch. Stick a magnesium ribbon in for a fuse")
			.pointAt(mouth)
			.placeNearTarget();
		scene.idle(30);
		scene.overlay().showControls(util.vector().topOf(pos), Pointing.DOWN, 30).rightClick()
			.withItem(ModRefinery.MAGNESIUM_RIBBON.asStack());
		scene.idle(5);
		fill(scene, pos, Fill.CHARGE, ThermiteCrucibleBlock.HOLDS, true);
		charges(scene, crucible, ThermiteCrucibleBlock.HOLDS, true);
		scene.idle(60);

		// the ribbon lit: it burns down with a white light, the white smoke of its oxide over it. The text goes before
		// the burn's own (until the first look in the game the two stood one over the other for a second)
		scene.overlay().showText(50)
			.attachKeyFrame()
			.text("Light the ribbon with flint and steel. Burning magnesium is hot enough to set thermite going")
			.pointAt(mouth)
			.placeNearTarget();
		scene.idle(20);
		scene.overlay().showControls(util.vector().topOf(pos), Pointing.DOWN, 30).rightClick()
			.withItem(new ItemStack(Items.FLINT_AND_STEEL));
		scene.idle(10);
		scene.world().modifyBlockEntityNBT(crucible, ThermiteCrucibleBlockEntity.class, nbt -> {
			nbt.putBoolean("Fused", false);
			nbt.putInt("Fuse", ThermiteCrucibleBlockEntity.FUSE_TICKS);
		});
		for (int left = ThermiteCrucibleBlockEntity.FUSE_TICKS; left > 0; left -= 5) {
			int fuse = left;
			scene.world().modifyBlockEntityNBT(crucible, ThermiteCrucibleBlockEntity.class,
				nbt -> nbt.putInt("Fuse", fuse));
			scene.idle(5);
		}

		// the burn: five seconds of white-hot sparks, and the hay catches
		scene.world().modifyBlockEntityNBT(crucible, ThermiteCrucibleBlockEntity.class, nbt -> {
			nbt.putInt("Fuse", 0);
			nbt.putInt("Burn", 100);
		});
		fill(scene, pos, Fill.BURNING, ThermiteCrucibleBlock.HOLDS, false);
		scene.effects().emitParticles(mouth, scene.effects().simpleParticleEmitter(ParticleTypes.FLASH, Vec3.ZERO), 1,
			1);
		scene.idle(25);
		scene.world().setBlock(hay.above(), Blocks.FIRE.defaultBlockState(), false);
		scene.overlay().showText(80)
			.attachKeyFrame()
			.colored(PonderPalette.RED)
			.text("The aluminium tears the oxygen off the oxide in a few seconds of white-hot sparks. Anything that burns within three blocks can catch")
			.pointAt(util.vector().topOf(hay));
		scene.idle(75);

		// cooling: a red glow under the smoke
		scene.world().modifyBlockEntityNBT(crucible, ThermiteCrucibleBlockEntity.class, nbt -> {
			nbt.putInt("Burn", 0);
			nbt.put("Charge", ItemStack.EMPTY.save(new CompoundTag()));
			nbt.putInt("Glow", ThermiteCrucibleBlockEntity.GLOW_TICKS);
			nbt.put("Left", left(ThermiteCrucibleBlock.HOLDS));
		});
		fill(scene, pos, Fill.GLOWING, ThermiteCrucibleBlock.HOLDS, false);
		scene.world().setBlock(hay.above(), Blocks.AIR.defaultBlockState(), false);
		scene.idle(60);
		scene.world().modifyBlockEntityNBT(crucible, ThermiteCrucibleBlockEntity.class, nbt -> nbt.putInt("Glow", 0));
		fill(scene, pos, Fill.SLAG, ThermiteCrucibleBlock.HOLDS, false);
		scene.idle(10);
		scene.overlay().showText(90)
			.attachKeyFrame()
			.colored(PonderPalette.GREEN)
			.text("Once it has cooled, each charge has left a button of metal under a crust of alumina. Take them out by hand, or with a hopper or funnel")
			.pointAt(mouth)
			.placeNearTarget();
		scene.idle(50);
		scene.overlay().showControls(util.vector().topOf(pos), Pointing.DOWN, 30).rightClick();
		scene.idle(10);
		scene.world().modifyBlockEntityNBT(crucible, ThermiteCrucibleBlockEntity.class,
			nbt -> nbt.put("Left", new ItemStackHandler(2).serializeNBT()));
		fill(scene, pos, Fill.EMPTY, 0, false);
		scene.idle(50);
		scene.overlay().showText(60)
			.text("The fire brick takes the heat, so the crucible is ready for the next charges")
			.pointAt(util.vector().blockSurface(pos, Direction.WEST))
			.placeNearTarget();
		scene.idle(70);
		scene.markAsFinished();
	}

	/** The crucible's block state, as its block entity keeps it in a level. */
	private static void fill(CreateSceneBuilder scene, BlockPos pos, Fill fill, int level, boolean fused) {
		scene.world().modifyBlock(pos, state -> state.setValue(ThermiteCrucibleBlock.FILL, fill)
			.setValue(ThermiteCrucibleBlock.LEVEL, level).setValue(ThermiteCrucibleBlock.FUSED, fused), false);
	}

	/** Its unlit charges of vanadium thermite, and whether a ribbon stands in them. */
	private static void charges(CreateSceneBuilder scene, Selection crucible, int count, boolean fused) {
		scene.world().modifyBlockEntityNBT(crucible, ThermiteCrucibleBlockEntity.class, nbt -> {
			nbt.put("Charge", ModRefinery.VANADIUM_THERMITE.asStack(count).save(new CompoundTag()));
			nbt.putBoolean("Fused", fused);
		});
	}

	/** What {@code charges} charges of vanadium thermite leave: a button and an alumina each. */
	private static CompoundTag left(int charges) {
		ItemStackHandler left = new ItemStackHandler(2);
		left.setStackInSlot(0, ModRefinery.VANADIUM_BUTTON.asStack(charges));
		left.setStackInSlot(1, new ItemStack(ModItems.ALUMINA.get(), charges));
		return left.serializeNBT();
	}
}
