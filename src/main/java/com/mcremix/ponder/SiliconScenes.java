package com.mcremix.ponder;

import java.util.function.Consumer;

import com.mcremix.McRemix;
import com.mcremix.registry.ModPowerGrid;
import com.mcremix.registry.ModSilicon;
import com.mcremix.silicon.CrystalPullerBlock;
import com.mcremix.silicon.CrystalPullerBlockEntity;
import com.mcremix.silicon.CrystalPullerBlockEntity.Status;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock;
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
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.items.ItemStackHandler;

/**
 * The Crystal Puller's scene (0.116.0): a Blaze Burner under it, a creative motor on its pull head, and a tank of argon
 * piped into its furnace's west side, the viewport and the pull chamber's window to the camera. Only the server works
 * it, so the scene sets what it is doing: the charge put in, the burner superheated, the melt (which goes on melting by
 * itself on the client) and the crystal drawn up a step at a time, as a minute's pull would be too long to watch.
 */
public class SiliconScenes {
	private static final String P_TYPE = "crystal_pulling/p_type_boule";

	public static void crystalPuller(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("crystal_puller", "Growing silicon crystals in a Crystal Puller");
		scene.configureBasePlate(0, 0, 5);
		// smaller and lower, so the motor on top sits under the title
		scene.scaleSceneView(0.8f);
		scene.setSceneOffsetY(-1);
		Scenery.showPlate(scene, util, "silicon/crystal_puller");
		scene.idle(5);

		BlockPos burner = util.grid().at(2, 1, 2);
		BlockPos furnace = util.grid().at(2, 2, 2);
		BlockPos head = furnace.above();
		BlockPos motor = head.above();
		Selection stand = util.select().position(burner);
		Selection puller = util.select().fromTo(2, 2, 2, 2, 3, 2);
		Selection drive = util.select().position(motor);
		Selection turning = util.select().position(motor).add(util.select().position(head));
		Selection argon = util.select().fromTo(0, 1, 2, 1, 2, 2);
		Vec3 port = util.vector().blockSurface(furnace, Direction.NORTH);
		Vec3 window = util.vector().blockSurface(head, Direction.NORTH);
		Vec3 pipe = util.vector().topOf(util.grid().at(1, 2, 2));

		scene.world().showSection(stand, Direction.DOWN);
		scene.idle(10);
		scene.world().showSection(puller, Direction.DOWN);
		scene.idle(15);
		scene.overlay().showText(100)
			.attachKeyFrame()
			.text("A Crystal Puller grows silicon into one single crystal, every atom in line, as chips need it: a furnace below, its pull chamber on top")
			.pointAt(window)
			.placeNearTarget();
		scene.idle(110);

		// the charge, by hand, the note to its right
		scene.overlay().showControls(port, Pointing.RIGHT, 30).rightClick()
			.withItem(new ItemStack(ModPowerGrid.POLYSILICON.get(), 2));
		scene.idle(35);
		scene.overlay().showControls(port, Pointing.RIGHT, 30).rightClick().withItem(ModSilicon.BORON_OXIDE.asStack());
		scene.idle(35);
		scene.overlay().showControls(port, Pointing.RIGHT, 30).rightClick().withItem(ModSilicon.QUARTZ_CRUCIBLE.asStack());
		state(scene, util, furnace, nbt -> {
			nbt.putString("Loaded", McRemix.asResource(P_TYPE).toString());
			nbt.putFloat("Melt", 0);
			nbt.putFloat("Pull", 0);
			nbt.putByte("Status", (byte) Status.TOO_COLD.ordinal());
		});
		scene.overlay().showText(110)
			.attachKeyFrame()
			.text("Put in a whole charge by hand, funnel or chute: two Polysilicon, a dopant and a Quartz Crucible. Boron Oxide grows P-type silicon, Red Phosphorus N-type")
			.pointAt(port)
			.placeNearTarget();
		scene.idle(120);

		scene.world().modifyBlock(burner, s -> s.setValue(BlazeBurnerBlock.HEAT_LEVEL, BlazeBurnerBlock.HeatLevel.SEETHING),
			false);
		scene.world().modifyBlock(furnace, s -> s.setValue(CrystalPullerBlock.LIT, true), false);
		state(scene, util, furnace, nbt -> {
			nbt.putBoolean("Hot", true);
			nbt.putByte("Status", (byte) Status.MELTING.ordinal());
		});
		scene.overlay().showText(100)
			.attachKeyFrame()
			.text("It takes Blazing heat to melt it: a Blaze Burner fed a Blaze Cake, or a Tungsten Heater at 1,200 °C")
			.pointAt(util.vector().blockSurface(burner, Direction.WEST))
			.placeNearTarget();
		scene.idle(110);

		scene.world().showSection(argon, Direction.EAST);
		scene.idle(15);
		scene.overlay().showText(100)
			.attachKeyFrame()
			.text("Pipe argon into either side of the furnace. It flows over the melt as the crystal grows, keeping the air off")
			.pointAt(pipe)
			.placeNearTarget();
		scene.idle(110);

		scene.world().showSection(drive, Direction.DOWN);
		scene.idle(15);
		scene.world().setKineticSpeed(turning, 16);
		state(scene, util, furnace, nbt -> {
			nbt.putFloat("Melt", 1);
			nbt.putByte("Status", (byte) Status.PULLING.ordinal());
		});
		scene.overlay().showText(110)
			.attachKeyFrame()
			.text("Turn the pull head's shaft and the seed draws the crystal up out of the melt: a minute at 16 RPM, longer slower")
			.pointAt(window)
			.placeNearTarget();
		grow(scene, util, furnace, 0, .55f, 110);

		scene.world().setKineticSpeed(turning, 32);
		state(scene, util, furnace, nbt -> {
			nbt.putFloat("Pull", 0);
			nbt.putByte("Status", (byte) Status.TOO_FAST.ordinal());
		});
		scene.effects().emitParticles(port, scene.effects().simpleParticleEmitter(ParticleTypes.SMOKE, new Vec3(0, .02, 0)),
			3, 4);
		scene.overlay().showText(100)
			.attachKeyFrame()
			.colored(PonderPalette.RED)
			.text("Faster than 16 RPM and the crystal loses its single structure: it melts back into the crucible, and the pull starts over")
			.pointAt(window)
			.placeNearTarget();
		scene.idle(110);

		scene.world().setKineticSpeed(turning, 16);
		state(scene, util, furnace, nbt -> nbt.putByte("Status", (byte) Status.PULLING.ordinal()));
		grow(scene, util, furnace, 0, 1, 80);
		made(scene, util, furnace, ModSilicon.P_TYPE_BOULE.asStack());
		scene.overlay().showControls(window, Pointing.LEFT, 50).withItem(ModSilicon.P_TYPE_BOULE.asStack());
		scene.overlay().showText(110)
			.attachKeyFrame()
			.colored(PonderPalette.GREEN)
			.text("The finished boule waits in the pull chamber for an empty hand or a funnel. The crucible cracks as it cools, so every charge takes a new one")
			.pointAt(window)
			.placeNearTarget();
		scene.idle(120);

		scene.overlay().showText(90)
			.text("Engineer's Goggles show how far along it is, and what it's waiting for")
			.pointAt(port)
			.placeNearTarget();
		scene.idle(100);
		scene.markAsFinished();
	}

	/** Draws the crystal from {@code from} to {@code to} of its length over {@code ticks}, a step every other tick. */
	static void grow(CreateSceneBuilder scene, SceneBuildingUtil util, BlockPos furnace, float from, float to,
		int ticks) {
		int steps = ticks / 2;
		for (int i = 1; i <= steps; i++) {
			float pull = from + (to - from) * i / steps;
			state(scene, util, furnace, nbt -> nbt.putFloat("Pull", pull));
			scene.idle(2);
		}
	}

	/** Leaves the finished crystal in the pull chamber, and the furnace cold. */
	static void made(CreateSceneBuilder scene, SceneBuildingUtil util, BlockPos furnace, ItemStack boule) {
		state(scene, util, furnace, nbt -> {
			nbt.remove("Loaded");
			nbt.putFloat("Melt", 0);
			nbt.putFloat("Pull", 0);
			nbt.putBoolean("Hot", false);
			nbt.putByte("Status", (byte) Status.IDLE.ordinal());
			ItemStackHandler made = new ItemStackHandler(1);
			made.setStackInSlot(0, boule);
			nbt.put("Made", made.serializeNBT());
		});
		scene.world().modifyBlock(furnace, s -> s.setValue(CrystalPullerBlock.LIT, false), false);
	}

	static void state(CreateSceneBuilder scene, SceneBuildingUtil util, BlockPos furnace,
		Consumer<CompoundTag> change) {
		scene.world().modifyBlockEntityNBT(util.select().position(furnace), CrystalPullerBlockEntity.class, change);
	}
}
