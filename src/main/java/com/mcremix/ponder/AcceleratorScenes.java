package com.mcremix.ponder;

import com.mcremix.McRemix;
import com.mcremix.accelerator.CyclotronBlock;
import com.mcremix.accelerator.CyclotronBlockEntity;
import com.mcremix.accelerator.CyclotronLayout;
import com.mcremix.accelerator.CyclotronPartBlock;
import com.mcremix.assembly.Blueprint;
import com.mcremix.fluids.Chemical;
import com.mcremix.registry.ModAccelerator;
import com.mcremix.registry.ModFluids;
import com.simibubi.create.AllItems;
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
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Ponder scenes for the accelerator (0.134.0, the element goal's last stage). cyclotron/intro: a copper cyclotron
 * built a layer at a time, wired, given a bismuth wheel, empty traps and helium, and run, its atoms going out into a
 * chest; then its goggles and its radiation. cyclotron/helium: a superconducting one, built a layer at a time so its
 * coils show, cold only while liquid helium fills its cryostat, which boils away and comes back out as gas.
 * atom_trap/intro: an empty trap, one holding an atom of oganesson, and one of francium hanging from a post. A Ponder level runs no circuit and no beam, so the scenes set what the cyclotron shows themselves: its
 * wheel, its status and its beam, read as a client reads them. The schematics are tools/gen_accelerator.py's; the
 * camera looks from the north-west, so the cyclotron's front (its target chamber) and its west side (its resonator)
 * face it, and the scene turns it round to show its ion source at the back.
 */
public class AcceleratorScenes {
	private static final Direction FACING = Direction.NORTH;

	public static void cyclotron(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("cyclotron_intro", "Making new elements in a Cyclotron");
		scene.configureBasePlate(0, 0, 9);
		scene.scaleSceneView(0.65f);
		scene.setSceneOffsetY(-1);
		Scenery.showPlate(scene, util, "cyclotron/intro");
		scene.idle(5);

		BlockPos origin = util.grid().at(2, 1, 2);
		Selection whole = util.select().fromTo(2, 1, 2, 6, 3, 6);
		BlockPos target = util.grid().at(4, 2, 2), resonator = util.grid().at(2, 2, 4), source = util.grid().at(4, 2, 6);
		Vec3 front = util.vector().blockSurface(target, Direction.NORTH);
		Vec3 west = util.vector().blockSurface(resonator, Direction.WEST);
		Vec3 back = util.vector().blockSurface(source, Direction.SOUTH);

		// built a layer at a time: the last block in forms it
		Blueprint blueprint = CyclotronLayout.COPPER;
		Assembling.unform(scene, blueprint, origin, FACING);
		for (int y = 0; y < CyclotronLayout.HEIGHT; y++) {
			scene.world().showSection(Assembling.layer(util, blueprint, origin, FACING, y), Direction.DOWN);
			scene.idle(10);
		}
		Assembling.form(scene, blueprint, origin, FACING, whole);
		scene.idle(15);
		scene.overlay().showText(100)
			.attachKeyFrame()
			.text("A Cyclotron is an industrial iron magnet five blocks square and three high, with eight Magnet Coils round each pole and four machines in its middle layer")
			.pointAt(util.vector().topOf(util.grid().at(4, 3, 4)))
			.placeNearTarget();
		scene.idle(110);

		// its supply, on the resonator's terminals
		scene.world().showSection(util.select().position(0, 1, 4), Direction.DOWN);
		scene.idle(10);
		scene.overlay().showText(90)
			.attachKeyFrame()
			.text("Wire the RF Resonator's two terminals across a supply. With copper coils it draws 8 kW while it runs")
			.pointAt(west)
			.placeNearTarget();
		scene.idle(100);

		// a wheel and empty traps in at the front
		scene.overlay().showControls(front, Pointing.DOWN, 40).rightClick()
			.withItem(ModAccelerator.WHEELS.get("bismuth").asStack());
		scene.idle(10);
		scene.overlay().showText(90)
			.attachKeyFrame()
			.text("The Target Chamber at its front takes a coated target wheel and empty Atom Traps, by hand or funnel")
			.pointAt(front)
			.placeNearTarget();
		scene.idle(50);
		scene.overlay().showControls(front, Pointing.DOWN, 40).rightClick()
			.withItem(new ItemStack(ModAccelerator.ATOM_TRAP.get(), 16));
		scene.idle(50);

		// the beam's element in at the back
		scene.rotateCameraY(180);
		scene.idle(25);
		ItemStack helium = new ItemStack(ForgeRegistries.ITEMS.getValue(McRemix.asResource("helium_ampoule")));
		scene.overlay().showControls(back, Pointing.DOWN, 40).rightClick().withItem(helium);
		scene.idle(10);
		scene.overlay().showText(100)
			.attachKeyFrame()
			.text("Feed the Ion Source at the back the beam's element: a nugget's worth, or a millibucket of a gas, makes two minutes of beam")
			.pointAt(back)
			.placeNearTarget();
		scene.idle(110);
		scene.rotateCameraY(-180);
		scene.idle(25);

		// running: helium on bismuth, astatine
		run(scene, util, whole, ModAccelerator.WHEELS.get("bismuth").asStack(), 2);
		scene.idle(20);
		scene.overlay().showText(110)
			.attachKeyFrame()
			.colored(PonderPalette.GREEN)
			.text("Beam and target add up: helium's 2 protons and bismuth's 83 make astatine, 85, about one atom a minute")
			.pointAt(front)
			.placeNearTarget();
		scene.idle(120);
		// out of the front into a chest
		scene.world().showSection(util.select().fromTo(4, 1, 1, 4, 2, 1), Direction.DOWN);
		scene.idle(15);
		Vec3 chest = util.vector().topOf(util.grid().at(4, 2, 1));
		scene.overlay().showControls(chest, Pointing.DOWN, 50)
			.withItem(ModAccelerator.TRAPS.get("astatine").asStack());
		scene.idle(10);
		scene.overlay().showText(90)
			.attachKeyFrame()
			.text("Each atom fills an empty trap, and the filled trap goes out of the front into a chest, funnel or belt")
			.pointAt(chest)
			.placeNearTarget();
		scene.idle(100);
		scene.overlay().showControls(util.vector().topOf(util.grid().at(4, 3, 2)), Pointing.DOWN, 60)
			.withItem(AllItems.GOGGLES.asStack());
		scene.overlay().showText(90)
			.attachKeyFrame()
			.text("Goggles show what it's making and how soon the next atom comes. The heavier the element, the longer")
			.pointAt(util.vector().topOf(util.grid().at(4, 3, 2)))
			.placeNearTarget();
		scene.idle(100);
		scene.overlay().showText(90)
			.attachKeyFrame()
			.colored(PonderPalette.RED)
			.text("While the beam runs, the Target Chamber is strongly radioactive: keep a few blocks off")
			.pointAt(util.vector().blockSurface(target, Direction.WEST))
			.placeNearTarget();
		scene.idle(100);
	}

	public static void helium(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("cyclotron_helium", "Superconducting coils and liquid helium");
		scene.configureBasePlate(0, 0, 9);
		scene.scaleSceneView(0.65f);
		scene.setSceneOffsetY(-1);
		Scenery.showPlate(scene, util, "cyclotron/helium");
		scene.idle(5);

		BlockPos origin = util.grid().at(2, 1, 2);
		Selection whole = util.select().fromTo(2, 1, 2, 6, 3, 6);
		BlockPos core = util.grid().at(2, 2, 4);
		Vec3 top = util.vector().topOf(util.grid().at(4, 3, 4));

		// the lower pole first, its eight coils in sight before the rest goes over them
		Blueprint blueprint = CyclotronLayout.SUPERCONDUCTING;
		Assembling.unform(scene, blueprint, origin, FACING);
		scene.world().showSection(Assembling.layer(util, blueprint, origin, FACING, 0), Direction.DOWN);
		scene.idle(15);
		scene.overlay().showText(100)
			.attachKeyFrame()
			.text("Built with Superconducting Coils, a Cyclotron bends the heavy beams too, calcium to zinc, and its coils draw no power")
			.pointAt(util.vector().topOf(util.grid().at(3, 1, 4)))
			.placeNearTarget();
		scene.idle(110);
		for (int y = 1; y < CyclotronLayout.HEIGHT; y++) {
			scene.world().showSection(Assembling.layer(util, blueprint, origin, FACING, y), Direction.DOWN);
			scene.idle(10);
		}
		Assembling.form(scene, blueprint, origin, FACING, whole);
		scene.idle(20);

		// cold only with liquid helium in it
		scene.overlay().showControls(top, Pointing.DOWN, 40).rightClick()
			.withItem(new ItemStack(ModFluids.chemical(Chemical.LIQUID_HELIUM).bucket().get()));
		scene.idle(10);
		scene.overlay().showText(90)
			.attachKeyFrame()
			.colored(PonderPalette.BLUE)
			.text("They work only cold. Pipe or pour Liquid Helium into it, and keep at least 100 mB in it")
			.pointAt(top)
			.placeNearTarget();
		scene.idle(20);
		scene.world().modifyBlockEntityNBT(util.select().position(core), CyclotronBlockEntity.class, nbt -> {
			CompoundTag helium = new CompoundTag();
			helium.putString("FluidName", "esoterra_core:liquid_helium");
			helium.putInt("Amount", 800);
			nbt.put("Cryostat", helium);
		});
		scene.idle(80);

		// boiling away, and back out as gas
		scene.effects().emitParticles(top.add(0, 0.1, 0),
			scene.effects().simpleParticleEmitter(ParticleTypes.SNOWFLAKE, new Vec3(0, 0.03, 0)), 2, 100);
		scene.overlay().showText(100)
			.attachKeyFrame()
			.text("It boils away a millibucket every 5 seconds, beam or not, and the helium comes back out of it to be liquefied again")
			.pointAt(top)
			.placeNearTarget();
		scene.idle(110);
		scene.overlay().showText(100)
			.attachKeyFrame()
			.text("Helium liquefies in an Expansion Valve as hydrogen does, but only with liquid hydrogen piped in to chill it first")
			.independent(10);
		scene.idle(110);

		run(scene, util, whole, ModAccelerator.WHEELS.get("californium").asStack(), 20);
		scene.idle(20);
		scene.overlay().showText(100)
			.attachKeyFrame()
			.colored(PonderPalette.GREEN)
			.text("Calcium on californium makes oganesson, the last element on the table: about one atom every 40 minutes")
			.pointAt(util.vector().blockSurface(util.grid().at(4, 2, 2), Direction.NORTH))
			.placeNearTarget();
		scene.idle(110);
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

	/**
	 * Sets the cyclotron running, as a client is told: its wheel in, its status working on a beam of {@code beam}'s
	 * element, and its blocks lit.
	 */
	private static void run(CreateSceneBuilder scene, SceneBuildingUtil util, Selection whole, ItemStack wheel, int beam) {
		scene.world().modifyBlockEntityNBT(util.select().position(2, 2, 4), CyclotronBlockEntity.class, nbt -> {
			nbt.put("Wheel", wheel.save(new CompoundTag()));
			nbt.putString("Status", CyclotronBlockEntity.Status.WORKING.name());
			nbt.putInt("Beam", beam);
		});
		scene.world().modifyBlocks(whole, AcceleratorScenes::lit, false);
	}

	/** Lights what a running cyclotron lights in the game: its core, target chamber, ion source and viewport. */
	private static BlockState lit(BlockState state) {
		if (state.getBlock() instanceof CyclotronPartBlock) {
			int part = CyclotronPartBlock.part(state);
			if (part == CyclotronLayout.TARGET || part == CyclotronLayout.SOURCE || part == CyclotronLayout.VIEWPORT)
				return state.setValue(CyclotronPartBlock.LIT, true);
			return state;
		}
		if (state.getBlock() instanceof CyclotronBlock)
			return state.setValue(CyclotronBlock.LIT, true);
		return state;
	}
}
