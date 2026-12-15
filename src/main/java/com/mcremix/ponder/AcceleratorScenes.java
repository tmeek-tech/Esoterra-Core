package com.mcremix.ponder;

import com.mcremix.McRemix;
import com.mcremix.accelerator.BeamlineBlock;
import com.mcremix.accelerator.CyclotronBlock;
import com.mcremix.accelerator.CyclotronBlockEntity;
import com.mcremix.accelerator.CyclotronLayout;
import com.mcremix.accelerator.CyclotronPartBlock;
import com.mcremix.accelerator.FormedHeartBlock;
import com.mcremix.accelerator.FormedPartBlock;
import com.mcremix.accelerator.IonInjectorBlockEntity;
import com.mcremix.accelerator.IonInjectorLayout;
import com.mcremix.accelerator.RfCavityBlock;
import com.mcremix.accelerator.RfCavityLayout;
import com.mcremix.accelerator.TargetStationBlockEntity;
import com.mcremix.accelerator.TargetStationLayout;
import com.mcremix.assembly.Blueprint;
import com.mcremix.element.PeriodicTable;
import com.mcremix.fluids.Chemical;
import com.mcremix.fluids.FluidPartMaterial;
import com.mcremix.registry.ModAccelerator;
import com.mcremix.registry.ModFluidBlocks;
import com.mcremix.registry.ModFluids;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;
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
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Ponder scenes for the accelerator (0.134.0, the element goal's last stage; since 0.135.0 a cyclotron of separate
 * multiblocks round its magnet). cyclotron/intro: the whole cyclotron built a part at a time, the magnet, an RF cavity
 * against each side, the ion injector on top, a turbomolecular pump on each back port, the beamline and the target
 * station; wired, fed helium, given a bismuth wheel and empty traps, and run, its atoms going out into a chest.
 * cyclotron/beamline: a beamline out of a magnet's front, losing its beam until a quadrupole focuses it, turned by a
 * bending magnet into a target station. cyclotron/helium: a copper magnet's cooling water, then one wound with
 * superconducting coils, built a layer at a time so they show, cold only while liquid helium fills it.
 * atom_trap/intro: the trap. A Ponder level runs no circuit and no beam, so the scenes set what the parts show
 * themselves: the magnet's status and beam, the glow of the injector's window and the station's, and the station's
 * wheel, read as a client reads them. The schematics are tools/gen_accelerator.py's; the camera looks from the
 * north-west, so the magnet's front, the west RF cavity's amplifier and the station's trap port face it, and the intro
 * turns round to show the pumps and the magnet's terminals at the back.
 */
public class AcceleratorScenes {
	private static final Direction FACING = Direction.NORTH;

	public static void cyclotron(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("cyclotron_intro", "Building a Cyclotron");
		scene.configureBasePlate(0, 0, 15);
		scene.scaleSceneView(0.5f);
		scene.setSceneOffsetY(-1);
		Scenery.showPlate(scene, util, "cyclotron/intro");
		scene.idle(5);

		// the magnet, a layer at a time
		BlockPos magnet = util.grid().at(4, 1, 6), heart = util.grid().at(7, 3, 12);
		Selection magnetAll = util.select().fromTo(4, 1, 6, 10, 4, 12);
		build(scene, util, CyclotronLayout.COPPER, magnet, FACING, magnetAll, 8);
		scene.idle(15);
		scene.overlay().showText(100)
			.attachKeyFrame()
			.text("A Cyclotron is five multiblocks in one. Its Magnet comes first: Industrial Iron round 16 Magnet Coils and a Dee Chamber")
			.pointAt(util.vector().topOf(util.grid().at(7, 4, 9)))
			.placeNearTarget();
		scene.idle(110);

		// an RF cavity against each side
		BlockPos west = util.grid().at(1, 1, 8), east = util.grid().at(11, 1, 8);
		Selection westAll = util.select().fromTo(1, 1, 8, 3, 3, 10), eastAll = util.select().fromTo(11, 1, 8, 13, 3, 10);
		Assembling.unform(scene, RfCavityLayout.BLUEPRINT, west, Direction.EAST);
		Assembling.unform(scene, RfCavityLayout.BLUEPRINT, east, Direction.WEST);
		for (int y = 0; y < 3; y++) {
			scene.world().showSection(Assembling.layer(util, RfCavityLayout.BLUEPRINT, west, Direction.EAST, y)
				.add(Assembling.layer(util, RfCavityLayout.BLUEPRINT, east, Direction.WEST, y)), Direction.DOWN);
			scene.idle(8);
		}
		Assembling.form(scene, RfCavityLayout.BLUEPRINT, west, Direction.EAST, westAll);
		Assembling.form(scene, RfCavityLayout.BLUEPRINT, east, Direction.WEST, eastAll);
		scene.idle(15);
		BlockPos amplifier = util.grid().at(1, 1, 9);
		scene.overlay().showText(100)
			.attachKeyFrame()
			.text("Against each side goes an RF Cavity: 13 Copper Casings round an open middle, and an RF Amplifier at its foot")
			.pointAt(util.vector().blockSurface(util.grid().at(12, 2, 8), Direction.NORTH))
			.placeNearTarget();
		scene.idle(110);

		// the ion injector on top
		BlockPos injector = util.grid().at(7, 5, 9), source = util.grid().at(7, 6, 9);
		build(scene, util, IonInjectorLayout.BLUEPRINT, injector, FACING, util.select().fromTo(7, 5, 9, 7, 6, 9), 8);
		scene.idle(15);
		scene.overlay().showText(80)
			.attachKeyFrame()
			.text("On its top stands the Ion Injector: an Ion Source on a Copper Magnet Coil")
			.pointAt(util.vector().blockSurface(source, Direction.WEST))
			.placeNearTarget();
		scene.idle(90);

		// round the back: the pumps, and the magnet's terminals
		scene.rotateCameraY(180);
		scene.idle(25);
		Selection back = util.select().fromTo(6, 1, 13, 8, 2, 14);
		scene.world().showSection(back, Direction.DOWN);
		scene.idle(10);
		scene.world().setKineticSpeed(util.select().fromTo(6, 2, 13, 8, 2, 14), 256);
		scene.idle(10);
		scene.overlay().showText(100)
			.attachKeyFrame()
			.text("Turbomolecular Pumps on its back ports pump the Dee Chamber to a vacuum at 256 RPM or more")
			.pointAt(util.vector().topOf(util.grid().at(8, 2, 13)))
			.placeNearTarget();
		scene.idle(110);
		scene.overlay().showText(90)
			.attachKeyFrame()
			.text("Copper coils draw 6 kW, through the two terminals on the Magnet's back")
			.pointAt(util.vector().blockSurface(heart, Direction.SOUTH))
			.placeNearTarget();
		scene.idle(100);
		scene.rotateCameraY(-180);
		scene.idle(25);

		// the beamline, and the target station at its end
		scene.world().showSection(util.select().fromTo(7, 2, 4, 7, 2, 5), Direction.DOWN);
		scene.idle(10);
		BlockPos stationOrigin = util.grid().at(6, 1, 1), station = util.grid().at(7, 2, 3);
		build(scene, util, TargetStationLayout.BLUEPRINT, stationOrigin, FACING, util.select().fromTo(6, 1, 1, 8, 2, 3), 8);
		scene.idle(15);
		scene.overlay().showText(110)
			.attachKeyFrame()
			.text("Out of its front, a beamline takes the beam to the Target Station: a Target Chamber on Steel Casings, between Lead and two Magnet Coils")
			.pointAt(util.vector().topOf(station))
			.placeNearTarget();
		scene.idle(120);

		// power for the RF cavities
		scene.world().showSection(util.select().position(0, 1, 9).add(util.select().position(14, 1, 9)), Direction.DOWN);
		scene.idle(10);
		scene.overlay().showText(100)
			.attachKeyFrame()
			.text("Wire each RF Amplifier to a supply: 1 kW for a light beam, 3 kW for a heavy one")
			.pointAt(util.vector().blockSurface(amplifier, Direction.WEST).add(0, 0.45, 0))
			.placeNearTarget();
		scene.idle(110);

		// the beam's element into the injector, a wheel and traps into the station
		ItemStack helium = new ItemStack(ForgeRegistries.ITEMS.getValue(McRemix.asResource("helium_ampoule")));
		Vec3 sourceFace = util.vector().blockSurface(source, Direction.NORTH);
		scene.overlay().showControls(util.vector().topOf(source), Pointing.DOWN, 40).rightClick().withItem(helium);
		scene.idle(10);
		scene.overlay().showText(100)
			.attachKeyFrame()
			.text("Feed the Ion Injector the beam's element: a nugget's worth, or a millibucket of a gas, makes two minutes of beam")
			.pointAt(sourceFace)
			.placeNearTarget();
		scene.idle(110);
		ItemStack bismuth = ModAccelerator.WHEELS.get("bismuth").asStack();
		Vec3 stationTop = util.vector().topOf(station);
		scene.overlay().showControls(stationTop, Pointing.DOWN, 40).rightClick().withItem(bismuth);
		scene.idle(10);
		scene.overlay().showText(90)
			.attachKeyFrame()
			.text("Give the Target Station a coated target wheel and empty Atom Traps, by hand or funnel")
			.pointAt(stationTop)
			.placeNearTarget();
		scene.idle(50);
		scene.overlay().showControls(stationTop, Pointing.DOWN, 40).rightClick()
			.withItem(new ItemStack(ModAccelerator.ATOM_TRAP.get(), 16));
		scene.idle(50);

		// running: helium on bismuth, astatine
		run(scene, util, util.select().everywhere(), heart, injector.above(), station, bismuth, 2);
		scene.idle(20);
		scene.overlay().showText(110)
			.attachKeyFrame()
			.colored(PonderPalette.GREEN)
			.text("Beam and target add up: helium's 2 protons and bismuth's 83 make astatine, 85, about one atom a minute")
			.pointAt(util.vector().blockSurface(util.grid().at(6, 2, 6), Direction.NORTH))
			.placeNearTarget();
		scene.idle(120);

		// out of the front into a chest
		scene.world().showSection(util.select().fromTo(7, 1, 0, 7, 2, 0), Direction.DOWN);
		scene.idle(15);
		Vec3 chest = util.vector().topOf(util.grid().at(7, 2, 0));
		scene.overlay().showControls(chest, Pointing.DOWN, 50).withItem(ModAccelerator.TRAPS.get("astatine").asStack());
		scene.idle(10);
		scene.overlay().showText(90)
			.attachKeyFrame()
			.text("Each atom fills a trap, and filled traps go out of the station's front into a chest, funnel or belt")
			.pointAt(chest.add(0, 0.3, 0))
			.placeNearTarget();
		scene.idle(100);
		Vec3 top = util.vector().topOf(util.grid().at(8, 4, 8));
		scene.overlay().showControls(top, Pointing.DOWN, 60).withItem(AllItems.GOGGLES.asStack());
		scene.overlay().showText(90)
			.attachKeyFrame()
			.text("Goggles on any part show how the whole Cyclotron stands, and what it's waiting for")
			.pointAt(top)
			.placeNearTarget();
		scene.idle(100);
		scene.overlay().showText(90)
			.attachKeyFrame()
			.colored(PonderPalette.RED)
			.text("While the beam runs, the Target Station is strongly radioactive: keep a few blocks off")
			.pointAt(util.vector().blockSurface(util.grid().at(8, 2, 2), Direction.WEST))
			.placeNearTarget();
		scene.idle(100);
	}

	public static void beamline(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("cyclotron_beamline", "Taking a Cyclotron's beam to its Target Station");
		scene.configureBasePlate(0, 0, 13);
		scene.scaleSceneView(0.6f);
		Scenery.showPlate(scene, util, "cyclotron/beamline");
		scene.idle(5);

		BlockPos port = util.grid().at(3, 2, 6), heart = util.grid().at(3, 3, 12);
		scene.world().showSection(util.select().fromTo(0, 1, 6, 6, 6, 12), Direction.DOWN);
		scene.idle(15);
		scene.overlay().showText(80)
			.attachKeyFrame()
			.text("A Cyclotron's beam leaves out of the port in the middle of its Magnet's front")
			.pointAt(util.vector().blockSurface(port, Direction.NORTH))
			.placeNearTarget();
		scene.idle(90);

		// a straight run of pipe: the beam spreads and is lost
		BlockPos middle = util.grid().at(3, 2, 4);
		BlockState pipeZ = ModAccelerator.BEAM_PIPE.getDefaultState().setValue(BeamlineBlock.AXIS, Direction.Axis.Z);
		scene.world().setBlock(middle, pipeZ, false);
		scene.world().showSection(util.select().fromTo(3, 2, 3, 3, 2, 5), Direction.DOWN);
		scene.idle(15);
		scene.overlay().showText(80)
			.attachKeyFrame()
			.text("Beam Pipes carry it on, level, to a Target Station's back")
			.pointAt(util.vector().topOf(util.grid().at(3, 2, 4)))
			.placeNearTarget();
		scene.idle(90);
		scene.overlay().showText(100)
			.colored(PonderPalette.RED)
			.text("But a beam spreads as it goes: more than 4 blocks on end without a Quadrupole Magnet, and it's lost against the pipe")
			.pointAt(util.vector().topOf(util.grid().at(3, 2, 3)))
			.placeNearTarget();
		scene.idle(110);
		scene.world().restoreBlocks(util.select().position(middle));
		scene.effects().emitParticles(util.vector().centerOf(middle),
			scene.effects().particleEmitterWithinBlockSpace(ParticleTypes.CLOUD, new Vec3(0, .02, 0)), 3, 1);
		scene.idle(10);
		scene.overlay().showText(90)
			.attachKeyFrame()
			.text("A Quadrupole Magnet squeezes it back into a thin line. Put one in at least every 4 blocks")
			.pointAt(util.vector().topOf(middle))
			.placeNearTarget();
		scene.idle(100);

		// a turn
		BlockPos bend = util.grid().at(3, 2, 2);
		scene.world().showSection(util.select().position(bend), Direction.DOWN);
		scene.idle(10);
		scene.overlay().showControls(util.vector().topOf(bend), Pointing.DOWN, 40).rightClick()
			.withItem(ModAccelerator.BENDING_MAGNET.asStack());
		scene.idle(10);
		scene.overlay().showText(100)
			.attachKeyFrame()
			.text("A Bending Magnet turns it round a corner. Placed at a beamline's end it turns right; sneak to turn left")
			.pointAt(util.vector().topOf(bend))
			.placeNearTarget();
		scene.idle(110);

		// on to the station
		scene.world().showSection(util.select().fromTo(4, 2, 2, 7, 2, 2), Direction.DOWN);
		scene.idle(10);
		scene.world().showSection(util.select().fromTo(8, 1, 1, 10, 2, 3), Direction.DOWN);
		scene.idle(10);
		scene.world().showSection(util.select().fromTo(11, 1, 2, 11, 2, 2), Direction.DOWN);
		scene.idle(15);
		scene.overlay().showText(100)
			.attachKeyFrame()
			.text("It can run up to 64 blocks, into the Target Station. Filled traps come out of the station's front")
			.pointAt(util.vector().topOf(util.grid().at(11, 2, 2)))
			.placeNearTarget();
		scene.idle(110);
		Vec3 top = util.vector().topOf(heart);
		scene.overlay().showControls(top, Pointing.DOWN, 60).withItem(AllItems.GOGGLES.asStack());
		scene.overlay().showText(90)
			.attachKeyFrame()
			.text("Goggles on the Magnet show how long its beamline is, or where the beam stops")
			.pointAt(top)
			.placeNearTarget();
		scene.idle(100);
	}

	public static void helium(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("cyclotron_helium", "Keeping a Cyclotron's coils cool");
		scene.configureBasePlate(0, 0, 11);
		scene.scaleSceneView(0.65f);
		Scenery.showPlate(scene, util, "cyclotron/helium");
		scene.idle(5);

		BlockPos origin = util.grid().at(2, 1, 2);
		Selection whole = util.select().fromTo(2, 1, 2, 8, 4, 8);
		// the cooling loop on the plate: a tank and a pump into the magnet, a pump out of it and a tank
		BlockPos inPump = util.grid().at(1, 1, 3), outPump = util.grid().at(1, 1, 7);
		BlockPos inTank = util.grid().at(0, 1, 3), outTank = util.grid().at(0, 1, 7);
		Selection loop = util.select().fromTo(0, 1, 3, 1, 2, 3).add(util.select().fromTo(0, 1, 7, 1, 2, 7));
		Selection pumps = util.select().position(inPump).add(util.select().position(outPump));
		Vec3 top = util.vector().topOf(util.grid().at(5, 4, 5));

		// copper coils, cooled by water
		scene.world().showSection(whole, Direction.DOWN);
		scene.idle(10);
		scene.world().showSection(loop, Direction.DOWN);
		scene.world().setKineticSpeed(pumps, 64);
		scene.idle(15);
		scene.overlay().showText(110)
			.attachKeyFrame()
			.text("Copper coils warm as they run. Pipe Water, Cold Water or Coolant through the Magnet, and it comes back out warm")
			.pointAt(util.vector().topOf(inTank.above()))
			.placeNearTarget();
		scene.idle(120);
		scene.overlay().showText(90)
			.colored(PonderPalette.RED)
			.text("With nothing to carry their heat away, they stop at 120 °C until they cool")
			.pointAt(top)
			.placeNearTarget();
		scene.idle(100);

		// superconducting coils, the lower ring first so they show
		scene.world().hideSection(loop, Direction.UP);
		scene.idle(10);
		scene.world().hideSection(whole, Direction.UP);
		scene.idle(20);
		Blueprint blueprint = CyclotronLayout.SUPERCONDUCTING;
		Assembling.unform(scene, blueprint, origin, FACING);
		scene.world().showSection(Assembling.layer(util, blueprint, origin, FACING, 0), Direction.DOWN);
		scene.idle(15);
		scene.overlay().showText(100)
			.attachKeyFrame()
			.text("Wound with Superconducting Magnet Coils, it bends the heavy beams too, calcium to zinc, and its coils draw no power")
			.pointAt(util.vector().topOf(util.grid().at(4, 1, 5)))
			.placeNearTarget();
		scene.idle(110);
		for (int y = 1; y < CyclotronLayout.MAGNET.height(); y++) {
			scene.world().showSection(Assembling.layer(util, blueprint, origin, FACING, y), Direction.DOWN);
			scene.idle(10);
		}
		Assembling.form(scene, blueprint, origin, FACING, whole);
		scene.world().modifyBlocks(whole, AcceleratorScenes::superconducting, false);
		scene.idle(20);

		// cold only with liquid helium in it, through pumps it doesn't crack
		scene.world().modifyBlocks(pumps, AcceleratorScenes::aluminium, false);
		tank(scene, util, inTank, "esoterra_core:liquid_helium", 12000);
		tank(scene, util, outTank, "esoterra_core:helium", 0);
		scene.world().showSection(loop, Direction.DOWN);
		scene.world().setKineticSpeed(pumps, 64);
		scene.idle(15);
		Vec3 inTop = util.vector().topOf(inTank.above());
		scene.overlay().showControls(inTop, Pointing.DOWN, 40).rightClick()
			.withItem(new ItemStack(ModFluids.chemical(Chemical.LIQUID_HELIUM).bucket().get()));
		scene.idle(10);
		scene.overlay().showText(90)
			.attachKeyFrame()
			.colored(PonderPalette.BLUE)
			.text("They work only cold: pipe in Liquid Helium, and keep at least 100 mB in")
			.pointAt(inTop)
			.placeNearTarget();
		scene.idle(20);
		scene.world().modifyBlockEntityNBT(util.select().position(5, 3, 8), CyclotronBlockEntity.class, nbt -> {
			CompoundTag helium = new CompoundTag();
			helium.putString("FluidName", "esoterra_core:liquid_helium");
			helium.putInt("Amount", 800);
			nbt.put("Cryostat", helium);
		});
		scene.idle(80);
		scene.overlay().showText(90)
			.colored(PonderPalette.RED)
			.text("Liquid helium cracks Steel, Iron and PVC: pipe it in Aluminium, Nickel, Brass or Copper")
			.pointAt(util.vector().topOf(inPump))
			.placeNearTarget();
		scene.idle(100);

		// boiling away, and back out as gas
		scene.effects().emitParticles(top.add(0, 0.1, 0),
			scene.effects().simpleParticleEmitter(ParticleTypes.SNOWFLAKE, new Vec3(0, 0.03, 0)), 2, 100);
		tank(scene, util, outTank, "esoterra_core:helium", 4000);
		scene.overlay().showText(100)
			.attachKeyFrame()
			.text("It boils off a millibucket every 5 seconds, beam or not. Pump the helium back out, to be liquefied again")
			.pointAt(util.vector().topOf(outTank.above()))
			.placeNearTarget();
		scene.idle(110);
		scene.overlay().showText(100)
			.attachKeyFrame()
			.text("Helium liquefies in an Expansion Valve as hydrogen does, but only with liquid hydrogen piped in to chill it first")
			.independent(10);
		scene.idle(110);
	}

	/** A one-block tank two high, from its foot: what it holds. */
	private static void tank(CreateSceneBuilder scene, SceneBuildingUtil util, BlockPos foot, String fluid, int amount) {
		scene.world().modifyBlockEntityNBT(util.select().position(foot), FluidTankBlockEntity.class, nbt -> {
			CompoundTag content = new CompoundTag();
			content.putString("FluidName", amount > 0 ? fluid : "minecraft:empty");
			content.putInt("Amount", amount);
			nbt.put("TankContent", content);
		});
	}

	public static void trap(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("atom_trap", "Keeping one atom: the Atom Trap");
		scene.configureBasePlate(0, 0, 5);
		scene.scaleSceneView(1.15f);
		Scenery.showPlate(scene, util, "atom_trap/intro");
		scene.idle(5);

		BlockPos empty = util.grid().at(1, 1, 2), full = util.grid().at(3, 1, 2);
		scene.world().showSection(util.select().position(empty), Direction.DOWN);
		scene.idle(15);
		scene.overlay().showText(90)
			.attachKeyFrame()
			.text("An Atom Trap holds a single atom in empty space, between its gold rings and two magnets")
			.pointAt(util.vector().blockSurface(empty, Direction.WEST))
			.placeNearTarget();
		scene.idle(100);

		scene.world().showSection(util.select().position(full), Direction.DOWN);
		scene.idle(15);
		scene.overlay().showText(100)
			.attachKeyFrame()
			.text("A Cyclotron fills empty ones. The atom loops round inside in its element's colour, and sealed in, it never decays")
			.pointAt(util.vector().blockSurface(full, Direction.WEST))
			.placeNearTarget();
		scene.idle(110);
		BlockPos hung = util.grid().at(1, 2, 4);
		scene.world().showSection(util.select().fromTo(0, 1, 4, 0, 3, 4).add(util.select().fromTo(1, 2, 4, 1, 3, 4)),
			Direction.DOWN);
		scene.idle(15);
		scene.overlay().showText(90)
			.attachKeyFrame()
			.text("Traps stand or hang like lanterns, and filled ones glow faintly. Broken, one drops as it was, atom and all")
			.pointAt(util.vector().blockSurface(hung, Direction.WEST))
			.placeNearTarget();
		scene.idle(100);
	}

	/** Builds one of the cyclotron's multiblocks a layer at a time, as a player would, and forms it as the last goes in. */
	private static void build(CreateSceneBuilder scene, SceneBuildingUtil util, Blueprint blueprint, BlockPos origin,
		Direction facing, Selection whole, int each) {
		Assembling.unform(scene, blueprint, origin, facing);
		for (int y = 0; y < layers(blueprint, facing); y++) {
			scene.world().showSection(Assembling.layer(util, blueprint, origin, facing, y), Direction.DOWN);
			scene.idle(each);
		}
		Assembling.form(scene, blueprint, origin, facing, whole);
	}

	/** How many layers a blueprint has. */
	private static int layers(Blueprint blueprint, Direction facing) {
		int top = 0;
		for (int part = 0; part < blueprint.parts(); part++)
			top = Math.max(top, blueprint.offset(part, facing).getY());
		return top + 1;
	}

	/**
	 * Sets the cyclotron running, as a client is told: the magnet working on a beam of {@code beam}'s element, the
	 * injector's window and the station's glowing in its colour, the wheel in the station, and what lights up lit.
	 */
	private static void run(CreateSceneBuilder scene, SceneBuildingUtil util, Selection all, BlockPos magnet,
		BlockPos injector, BlockPos station, ItemStack wheel, int beam) {
		int colour = PeriodicTable.get(beam).colour() | 0xFF000000;
		scene.world().modifyBlockEntityNBT(util.select().position(magnet), CyclotronBlockEntity.class, nbt -> {
			nbt.put("Wheel", wheel.save(new CompoundTag()));
			nbt.putString("Status", CyclotronBlockEntity.Status.WORKING.name());
			nbt.putInt("Beam", beam);
		});
		scene.world().modifyBlockEntityNBT(util.select().position(injector), IonInjectorBlockEntity.class,
			nbt -> nbt.putInt("Glow", colour));
		scene.world().modifyBlockEntityNBT(util.select().position(station), TargetStationBlockEntity.class, nbt -> {
			nbt.put("Wheel", wheel.save(new CompoundTag()));
			nbt.putInt("Glow", colour);
		});
		scene.world().modifyBlocks(all, AcceleratorScenes::lit, false);
	}

	/**
	 * Lights what a running cyclotron lights in the game: the magnet's heart and its viewports' blocks, each RF cavity's
	 * amplifier, the ion source and the target chamber.
	 */
	private static BlockState lit(BlockState state) {
		if (state.getBlock() instanceof CyclotronPartBlock)
			return CyclotronLayout.glows(CyclotronLayout.part(state)) ? state.setValue(FormedPartBlock.LIT, true) : state;
		if (state.getBlock() instanceof CyclotronBlock)
			return state.setValue(CyclotronBlock.LIT, true);
		if (state.getBlock() instanceof RfCavityBlock)
			return state.setValue(RfCavityBlock.LIT, true);
		if (state.getBlock() instanceof FormedHeartBlock<?>)
			return state.setValue(FormedPartBlock.LIT, true);
		return state;
	}

	/** A magnet's block wound with superconducting coils. */
	private static BlockState superconducting(BlockState state) {
		return state.hasProperty(CyclotronBlock.SUPERCONDUCTING) ? state.setValue(CyclotronBlock.SUPERCONDUCTING, true)
			: state;
	}

	/** Steel pipes and pumps as aluminium ones, which liquid helium doesn't crack. */
	private static BlockState aluminium(BlockState state) {
		if (state.is(ModFluidBlocks.pipe(FluidPartMaterial.STEEL).get()))
			return copied(state, ModFluidBlocks.pipe(FluidPartMaterial.ALUMINIUM).getDefaultState());
		if (state.is(ModFluidBlocks.pump(FluidPartMaterial.STEEL).get()))
			return copied(state, ModFluidBlocks.pump(FluidPartMaterial.ALUMINIUM).getDefaultState());
		return state;
	}

	private static BlockState copied(BlockState from, BlockState to) {
		for (Property<?> property : from.getProperties())
			if (to.hasProperty(property))
				to = with(to, from, property);
		return to;
	}

	private static <T extends Comparable<T>> BlockState with(BlockState to, BlockState from, Property<T> property) {
		return to.setValue(property, from.getValue(property));
	}
}
