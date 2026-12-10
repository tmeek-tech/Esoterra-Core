package com.mcremix.ponder;

import java.util.List;

import com.mcremix.crucible.CrucibleBlockEntity;
import com.mcremix.cupel.CupelBlock;
import com.mcremix.cupel.CupelBlockEntity;
import com.mcremix.fluids.MoltenMetal;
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
import net.minecraft.nbt.ListTag;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.items.ItemStackHandler;

/**
 * Ponder scene for the Cupel (0.121.0): a crucible on a campfire tips an ingot's worth of molten lead into a cupel on a
 * fed Blaze Burner, the lead soaks away and stains the bone ash, and the silver bead it leaves flashes and is taken; then
 * what a spent cupel is. Only the server soaks, so the scene sets what the cupel holds a step at a time (the client
 * still puffs litharge fume off it while it is hot and holds lead).
 */
public class CupelScenes {
	/** A cupel's rim, where a stream lands on it ({@link CupelBlock#DISH}). */
	private static final float CUPEL_TOP = 2 + 4 / 16f;

	public static void cupel(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("cupel", "Parting silver from lead in a Cupel");
		scene.configureBasePlate(0, 0, 5);
		Scenery.showPlate(scene, util, "cupel/cupel");
		scene.idle(5);

		BlockPos burner = util.grid().at(2, 1, 2);
		BlockPos cupelPos = util.grid().at(2, 2, 2);
		BlockPos crucible = util.grid().at(3, 2, 2);
		Selection cupel = util.select().position(cupelPos);
		Selection pot = util.select().position(crucible);
		Selection drive = util.select().fromTo(3, 2, 3, 3, 2, 4);
		Vec3 hollow = util.vector().of(2.5, 2 + CupelBlock.HOLLOW[1] / 16, 2.5);

		scene.world().showSection(util.select().position(burner), Direction.DOWN);
		scene.idle(10);
		scene.world().showSection(cupel, Direction.DOWN);
		scene.idle(20);
		scene.overlay().showText(90)
			.attachKeyFrame()
			.text("A Cupel, four bone ash pressed into a dish, parts silver from lead. It works over anything Searing")
			.pointAt(util.vector().blockSurface(cupelPos, Direction.WEST))
			.placeNearTarget();
		scene.idle(100);

		// the crucible on its campfire, an ingot of lead over what it holds tipped at 55 degrees (CrucibleScenes)
		scene.world().showSection(util.select().position(3, 1, 2), Direction.DOWN);
		scene.idle(5);
		scene.world().showSection(pot, Direction.DOWN);
		lead(scene, pot, 360);
		scene.idle(5);
		scene.world().showSection(drive, Direction.NORTH);
		scene.idle(20);
		scene.overlay().showText(90)
			.attachKeyFrame()
			.text("Pour or pipe in molten lead, four ingots' worth at a time. Galena's lead carries a little silver")
			.pointAt(util.vector().topOf(crucible))
			.placeNearTarget();
		scene.idle(50);

		// a turn of the shaft at 32 RPM tips the pot 2.4 degrees a tick: 23 ticks pour the 90 mB over 270
		scene.world().setKineticSpeed(drive.add(pot), 32);
		scene.idle(23);
		scene.world().setKineticSpeed(drive.add(pot), 0);
		pour(scene, pot);
		cupel(scene, cupel, 45, 0, 0, true);
		scene.idle(4);
		cupel(scene, cupel, 90, 0, 0, true);
		lead(scene, pot, 270);
		stopPouring(scene, pot);
		scene.idle(20);
		scene.world().setKineticSpeed(drive.add(pot), -32);
		scene.idle(23);
		scene.world().setKineticSpeed(drive.add(pot), 0);
		scene.idle(10);

		// the lead soaks away while this shows, and the bead flashes once it has gone
		scene.overlay().showText(90)
			.attachKeyFrame()
			.text("The lead burns to litharge and soaks into the bone ash, staining it. An ingot's worth goes in ten seconds, Blazing in five")
			.pointAt(hollow)
			.placeNearTarget();
		cupel(scene, cupel, 60, 30, 0, true);
		scene.world().modifyBlock(cupelPos, state -> state.setValue(CupelBlock.SOAK, 1), false);
		scene.idle(45);
		cupel(scene, cupel, 30, 60, 0, true);
		scene.idle(45);
		cupel(scene, cupel, 0, 90, 1, true);
		scene.effects().emitParticles(hollow,
			scene.effects().simpleParticleEmitter(ParticleTypes.END_ROD, new Vec3(0, .06, 0)), 6, 3);
		scene.effects().emitParticles(hollow.add(0, .1, 0),
			scene.effects().simpleParticleEmitter(ParticleTypes.FLASH, Vec3.ZERO), 1, 1);
		scene.idle(10);
		scene.overlay().showText(90)
			.attachKeyFrame()
			.colored(PonderPalette.GREEN)
			.text("As the last of the lead goes, the bead it leaves flashes: silver, a nugget for every ingot of lead")
			.pointAt(hollow)
			.placeNearTarget();
		scene.idle(100);

		scene.overlay().showControls(util.vector().topOf(cupelPos), Pointing.DOWN, 30).rightClick();
		scene.idle(10);
		cupel(scene, cupel, 0, 90, 0, true);
		scene.overlay().showText(70)
			.text("Take the bead with an empty hand, or let a funnel pull it out")
			.pointAt(util.vector().topOf(cupelPos))
			.placeNearTarget();
		scene.idle(80);

		cupel(scene, cupel, 0, CupelBlockEntity.LIFE, 0, true);
		scene.world().modifyBlock(cupelPos, state -> state.setValue(CupelBlock.SOAK, 3), false);
		scene.idle(10);
		scene.overlay().showText(100)
			.attachKeyFrame()
			.colored(PonderPalette.RED)
			.text("Sixteen ingots of lead later it's spent and takes no more. Crushed, it gives back some of its bone ash, but not the lead")
			.pointAt(util.vector().blockSurface(cupelPos, Direction.WEST))
			.placeNearTarget();
		scene.idle(110);
		scene.markAsFinished();
	}

	/** What the cupel holds: lead, what has soaked in, the bead, and whether it is on the heat. */
	private static void cupel(CreateSceneBuilder scene, Selection cupel, int lead, int soaked, int bead, boolean hot) {
		scene.world().modifyBlockEntityNBT(cupel, CupelBlockEntity.class, nbt -> {
			nbt.putInt("Lead", lead);
			nbt.putInt("Soaked", soaked);
			nbt.putInt("Bead", bead);
			nbt.putBoolean("Hot", hot);
		});
	}

	/** The crucible's lead. */
	private static void lead(CreateSceneBuilder scene, Selection pot, int amount) {
		scene.world().modifyBlockEntityNBT(pot, CrucibleBlockEntity.class, nbt -> {
			ListTag list = new ListTag();
			for (FluidStack fluid : List.of(MoltenMetal.LEAD.stack(amount)))
				list.add(fluid.writeToNBT(new CompoundTag()));
			nbt.put("Fluids", list);
			nbt.put("Items", new ItemStackHandler(27).serializeNBT());
		});
	}

	private static void pour(CreateSceneBuilder scene, Selection pot) {
		scene.world().modifyBlockEntityNBT(pot, CrucibleBlockEntity.class, nbt -> {
			nbt.put("Pouring", MoltenMetal.LEAD.stack(1).writeToNBT(new CompoundTag()));
			nbt.putFloat("StreamBottom", CUPEL_TOP);
		});
	}

	private static void stopPouring(CreateSceneBuilder scene, Selection pot) {
		scene.world().modifyBlockEntityNBT(pot, CrucibleBlockEntity.class, nbt -> nbt.remove("Pouring"));
	}
}
