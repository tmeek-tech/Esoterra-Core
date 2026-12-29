package com.mcremix.ponder;

import java.util.function.Consumer;

import org.patryk3211.powergrid.ponder.base.PowerGridSceneBuilder;

import com.mcremix.energistics.Energistics;
import com.mcremix.fluids.MoltenMetal;
import com.mcremix.registry.ModFluids;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;

import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.fluids.FluidStack;

/**
 * Ponder scenes for Applied Energistics' networks (0.165.0), from a first one wired to Power Grid to a cable to the moon.
 * How that mod's blocks look is kept in their saved data, which these scenes change to light them, fill them and join them up; the builds are
 * tools/gen_energistics_ponder.py's.
 */
public class NetworkScenes {
	public static void first(SceneBuilder builder, SceneBuildingUtil util) {
		PowerGridSceneBuilder scene = new PowerGridSceneBuilder(builder);
		scene.title("me_network", "Starting a storage network");
		scene.configureBasePlate(0, 0, 5);
		Scenery.showPlate(scene, util, "energistics/network");
		scene.idle(5);

		BlockPos acceptor = util.grid().at(4, 1, 3), connector = util.grid().at(4, 1, 2), battery = util.grid().at(4, 1, 0);
		BlockPos cell = util.grid().at(3, 1, 3), drive = util.grid().at(2, 1, 3), terminal = util.grid().at(1, 2, 3);
		Selection cable = util.select().fromTo(3, 2, 3, 4, 2, 3), all = util.select().fromTo(1, 1, 3, 4, 2, 3);
		power(scene, all, false);
		cells(scene, util, drive, 0);

		scene.world().showSection(util.select().position(acceptor), Direction.DOWN);
		scene.idle(5);
		scene.world().showSection(util.select().position(connector), Direction.SOUTH);
		scene.world().showSection(util.select().position(battery), Direction.DOWN);
		scene.idle(10);
		scene.electric().connect(battery, 0, connector, 0, DyeColor.RED);
		scene.idle(5);
		scene.electric().connect(battery, 1, connector, 1, DyeColor.BLACK);
		scene.idle(10);
		scene.overlay().showText(110)
			.attachKeyFrame()
			.text("Applied Energistics runs on power of its own, AE. An Energy Acceptor makes it from what a Device Connector gives: 1 AE a tick for every volt")
			.pointAt(util.vector().topOf(acceptor))
			.placeNearTarget();
		scene.idle(120);

		scene.world().showSection(util.select().position(cell), Direction.DOWN);
		scene.idle(5);
		scene.world().showSection(cable, Direction.DOWN);
		scene.idle(10);
		power(scene, util.select().fromTo(3, 1, 3, 4, 2, 3), true);
		scene.idle(5);
		scene.overlay().showText(100)
			.attachKeyFrame()
			.text("Cable joins everything it touches into one network. An Energy Cell keeps some power by, so a dip doesn't put the lights out")
			.pointAt(util.vector().blockSurface(cell, Direction.NORTH))
			.placeNearTarget();
		scene.idle(110);

		scene.world().showSection(util.select().fromTo(2, 1, 3, 2, 2, 3), Direction.DOWN);
		scene.idle(10);
		power(scene, util.select().fromTo(2, 1, 3, 2, 2, 3), true);
		scene.overlay().showControls(util.vector().blockSurface(drive, Direction.NORTH), Pointing.RIGHT, 40).rightClick()
			.withItem(EnergisticsScenes.stack("item_storage_cell_1k", 1));
		for (int i = 1; i <= 7; i++) {
			scene.idle(5);
			cells(scene, util, drive, i);
		}
		scene.overlay().showText(110)
			.attachKeyFrame()
			.text("An ME Drive holds ten storage cells. An item cell takes 63 kinds of thing whatever its size: big ones suit a lot of a few, small ones a few of a lot")
			.pointAt(util.vector().blockSurface(drive, Direction.NORTH))
			.placeNearTarget();
		scene.idle(120);
		scene.overlay().showText(80)
			.text("A fluid cell does the same for 18 fluids, molten metal and liquid helium included")
			.pointAt(util.vector().blockSurface(drive, Direction.NORTH))
			.placeNearTarget();
		scene.idle(90);

		scene.world().showSection(util.select().fromTo(1, 1, 3, 1, 2, 3), Direction.DOWN);
		scene.idle(10);
		power(scene, util.select().position(terminal), true);
		scene.idle(5);
		scene.overlay().showText(100)
			.attachKeyFrame()
			.colored(PonderPalette.GREEN)
			.text("A terminal opens all of it at once, to search, take from and add to. A Storage Monitor beside it keeps count of one thing")
			.pointAt(util.vector().blockSurface(terminal, Direction.NORTH))
			.placeNearTarget();
		scene.idle(110);
		scene.markAsFinished();
	}

	/** Leaves the first few of a drive's cells in it, as its schematic has them. */
	private static void cells(CreateSceneBuilder scene, SceneBuildingUtil util, BlockPos drive, int count) {
		scene.world().restoreBlocks(util.select().position(drive));
		look(scene, util.select().position(drive), visual -> {
			for (int i = count; i < 10; i++)
				visual.remove("cell" + i);
			visual.putBoolean("online", count > 0);
		});
	}

	public static void channels(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("me_channels", "Sharing out channels");
		scene.configureBasePlate(0, 0, 6);
		scene.scaleSceneView(0.9f);
		Scenery.showPlate(scene, util, "energistics/channels");
		scene.idle(5);

		Selection wall = util.select().fromTo(1, 1, 4, 4, 3, 4), column = util.select().fromTo(4, 1, 4, 4, 3, 4);
		Selection ninth = util.select().position(1, 3, 4);
		Selection eight = util.select().fromTo(1, 1, 4, 4, 2, 4).add(util.select().fromTo(2, 3, 4, 4, 3, 4));
		Vec3 last = util.vector().blockSurface(util.grid().at(1, 3, 4), Direction.NORTH);
		scene.world().showSection(column, Direction.DOWN);
		scene.idle(5);
		for (int y = 1; y <= 3; y++) {
			scene.world().showSection(util.select().fromTo(y == 3 ? 2 : 1, y, 4, 3, y, 4), Direction.SOUTH);
			scene.idle(4);
		}
		scene.idle(10);
		scene.overlay().showText(100)
			.attachKeyFrame()
			.text("Everything that stores, shows or moves things takes up a channel. On its own, a network has eight to go round")
			.pointAt(util.vector().blockSurface(util.grid().at(2, 2, 4), Direction.NORTH))
			.placeNearTarget();
		scene.idle(110);

		scene.world().showSection(ninth, Direction.SOUTH);
		scene.idle(12);
		look(scene, wall, visual -> {
			if (!visual.contains("connections"))
				visual.putBoolean("missingChannel", true);
		});
		scene.idle(8);
		scene.overlay().showText(80)
			.attachKeyFrame()
			.colored(PonderPalette.RED)
			.text("Add a ninth and none of them work")
			.pointAt(last)
			.placeNearTarget();
		scene.idle(90);

		Block controller = Energistics.block("controller");
		for (int y = 3; y >= 1; y--) {
			scene.world().setBlock(util.grid().at(4, y, 4), set(set(controller.defaultBlockState(), "state", "online"), "type",
				"column_y"), true);
			scene.idle(4);
		}
		look(scene, wall, visual -> visual.putBoolean("missingChannel", false));
		scene.idle(8);
		scene.overlay().showText(100)
			.attachKeyFrame()
			.colored(PonderPalette.GREEN)
			.text("An ME Controller puts 32 channels on every one of its faces. A network can only have the one, so keep its blocks together")
			.pointAt(util.vector().blockSurface(util.grid().at(4, 2, 4), Direction.NORTH))
			.placeNearTarget();
		scene.idle(110);

		scene.world().hideSection(util.select().fromTo(1, 1, 4, 3, 3, 4), Direction.SOUTH);
		scene.idle(15);
		scene.world().showSection(util.select().fromTo(5, 1, 1, 5, 1, 4), Direction.WEST);
		scene.idle(10);
		for (int x = 4; x >= 0; x--) {
			scene.world().showSection(util.select().fromTo(x, 1, 1, x, 2, 3), Direction.DOWN);
			scene.idle(3);
		}
		scene.idle(12);
		scene.overlay().showText(100)
			.attachKeyFrame()
			.text("Plain cable carries 8 channels, dense cable 32. Run dense out from the controller, and branch off it in plain")
			.pointAt(util.vector().centerOf(1, 1, 2))
			.placeNearTarget();
		scene.idle(110);
		scene.overlay().showText(110)
			.attachKeyFrame()
			.text("Smart cable lights a line for each channel in use. Dyed apart, two can run side by side without joining")
			.pointAt(util.vector().centerOf(1, 1, 1))
			.placeNearTarget();
		scene.idle(120);
		scene.markAsFinished();
	}

	public static void buses(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("me_buses", "Letting the network do the carrying");
		scene.configureBasePlate(0, 0, 5);
		Scenery.showPlate(scene, util, "energistics/buses");
		scene.idle(5);

		BlockPos millstone = util.grid().at(3, 1, 3), vault = util.grid().at(1, 1, 3), tank = util.grid().at(0, 1, 3);
		Selection cog = util.select().fromTo(3, 1, 4, 3, 2, 4);
		scene.world().showSection(util.select().fromTo(4, 1, 3, 4, 2, 3), Direction.DOWN);
		scene.idle(5);
		scene.world().showSection(util.select().position(millstone).add(cog), Direction.DOWN);
		scene.world().setKineticSpeed(cog, 32);
		scene.world().setKineticSpeed(util.select().position(millstone), -32);
		scene.idle(10);
		scene.world().showSection(util.select().position(3, 2, 3), Direction.DOWN);
		scene.idle(15);
		scene.overlay().showText(90)
			.attachKeyFrame()
			.text("Buses are a network's hands. An Export Bus puts whatever you set it to into the block it faces")
			.pointAt(util.vector().blockSurface(millstone, Direction.UP))
			.placeNearTarget();
		scene.idle(100);

		scene.world().showSection(util.select().fromTo(2, 1, 3, 2, 2, 3), Direction.DOWN);
		scene.idle(15);
		scene.overlay().showText(100)
			.attachKeyFrame()
			.text("An Import Bus takes things out: all of it, unless you say what. With both, the Millstone runs itself")
			.pointAt(util.vector().blockSurface(util.grid().at(2, 1, 3), Direction.NORTH))
			.placeNearTarget();
		scene.idle(110);

		scene.world().showSection(util.select().fromTo(1, 1, 3, 1, 2, 3), Direction.DOWN);
		scene.idle(15);
		scene.overlay().showText(100)
			.attachKeyFrame()
			.text("A Storage Bus makes whatever it's on part of the network's storage, as if it were one big cell. Any vault, chest or tank will do")
			.pointAt(util.vector().blockSurface(vault, Direction.NORTH))
			.placeNearTarget();
		scene.idle(110);

		scene.world().showSection(util.select().fromTo(0, 1, 3, 0, 2, 3), Direction.DOWN);
		scene.idle(15);
		scene.overlay().showText(100)
			.attachKeyFrame()
			.text("They all carry fluids too, however hot, cold or corrosive. Even molten copper leaves the cable cool to the touch")
			.pointAt(util.vector().blockSurface(tank, Direction.NORTH))
			.placeNearTarget();
		scene.idle(110);
		scene.markAsFinished();
	}

	public static void autocrafting(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("me_autocrafting", "Crafting to order");
		scene.configureBasePlate(0, 0, 6);
		scene.scaleSceneView(0.9f);
		Scenery.showPlate(scene, util, "energistics/autocrafting");
		scene.idle(5);

		BlockPos monitor = util.grid().at(4, 2, 3), provider = util.grid().at(2, 1, 3), second = util.grid().at(2, 1, 1);
		BlockPos terminal = util.grid().at(3, 2, 3), assembler = util.grid().at(1, 1, 3), upper = util.grid().at(2, 2, 3);
		BlockPos millstone = util.grid().at(1, 1, 1);
		Selection cog = util.select().fromTo(0, 1, 1, 0, 2, 1);
		scene.world().showSection(util.select().fromTo(4, 1, 3, 5, 2, 4), Direction.DOWN);
		scene.idle(15);
		scene.overlay().showText(110)
			.attachKeyFrame()
			.text("A Crafting CPU runs one order at a time. Build it as a solid box, with at least one block of crafting storage in it to hold the parts")
			.pointAt(util.vector().blockSurface(monitor, Direction.NORTH))
			.placeNearTarget();
		scene.idle(120);

		scene.world().showSection(util.select().fromTo(3, 1, 3, 3, 2, 3), Direction.EAST);
		scene.idle(5);
		scene.world().showSection(util.select().position(provider), Direction.EAST);
		scene.idle(10);
		scene.overlay().showControls(util.vector().blockSurface(provider, Direction.NORTH), Pointing.RIGHT, 60).rightClick()
			.withItem(EnergisticsScenes.stack("crafting_pattern", 1));
		scene.overlay().showText(100)
			.attachKeyFrame()
			.text("Write a recipe onto a Blank Pattern at a Pattern Encoding Terminal, and put it in an ME Pattern Provider")
			.pointAt(util.vector().blockSurface(terminal, Direction.NORTH))
			.placeNearTarget();
		scene.idle(110);

		scene.world().showSection(util.select().position(assembler), Direction.EAST);
		scene.world().showSection(util.select().position(upper), Direction.DOWN);
		scene.idle(15);
		scene.overlay().showText(90)
			.attachKeyFrame()
			.text("Molecular Assemblers touching the provider make its crafting table recipes")
			.pointAt(util.vector().blockSurface(assembler, Direction.NORTH))
			.placeNearTarget();
		scene.idle(100);

		scene.world().showSection(util.select().fromTo(3, 1, 1, 3, 1, 2), Direction.SOUTH);
		scene.idle(5);
		scene.world().showSection(util.select().fromTo(1, 1, 1, 2, 1, 1).add(cog), Direction.DOWN);
		scene.world().setKineticSpeed(cog, 32);
		scene.world().setKineticSpeed(util.select().position(millstone), -32);
		scene.idle(5);
		scene.world().showSection(util.select().fromTo(1, 2, 1, 3, 2, 1), Direction.DOWN);
		scene.idle(15);
		scene.overlay().showText(100)
			.attachKeyFrame()
			.text("Any other machine will do for its own recipes: a provider fills it, and an Import Bus brings back what it makes")
			.pointAt(util.vector().blockSurface(second, Direction.NORTH))
			.placeNearTarget();
		scene.idle(110);
		scene.overlay().showText(110)
			.attachKeyFrame()
			.colored(PonderPalette.GREEN)
			.text("Then order from a terminal. The network works out the parts, and the parts of the parts, and makes the lot")
			.pointAt(util.vector().blockSurface(terminal, Direction.NORTH))
			.placeNearTarget();
		scene.idle(120);
		scene.markAsFinished();
	}

	/** The bridge's rings are told by their server where in it they stand and whether it runs: here the scene does. */
	public static void bridge(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("quantum_bridge", "A cable to the moon");
		scene.configureBasePlate(0, 0, 7);
		scene.scaleSceneView(0.8f);
		Scenery.showPlate(scene, util, "energistics/bridge");
		scene.idle(5);

		Block ring = Energistics.block("quantum_ring");
				Selection moonCable = util.select().fromTo(1, 1, 2, 1, 1, 3);
		BlockPos here = util.grid().at(5, 2, 4), there = util.grid().at(1, 2, 4);
		for (BlockPos link : new BlockPos[] { here, there })
			for (int x = -1; x <= 1; x++)
				for (int y = -1; y <= 1; y++)
					scene.world().modifyBlock(link.offset(x, y, 0), state -> set(state, "formed", "false"), false);
		power(scene, moonCable, false);

		scene.world().showSection(util.select().fromTo(5, 1, 1, 5, 1, 3), Direction.DOWN);
		scene.idle(5);
		for (int y = 1; y <= 3; y++) {
			scene.world().showSection(util.select().fromTo(4, y, 4, 6, y, 4), Direction.DOWN);
			scene.idle(4);
		}
		scene.idle(10);
		scene.overlay().showText(100)
			.attachKeyFrame()
			.text("Eight ME Quantum Rings around a Link Chamber make one end of a bridge")
			.pointAt(util.vector().blockSurface(here, Direction.NORTH))
			.placeNearTarget();
		scene.idle(110);
		scene.world().showSection(moonCable, Direction.DOWN);
		scene.idle(5);
		for (int y = 1; y <= 3; y++) {
			scene.world().showSection(util.select().fromTo(0, y, 4, 2, y, 4), Direction.DOWN);
			scene.idle(4);
		}
		scene.idle(10);
		scene.overlay().showText(80)
			.attachKeyFrame()
			.text("Build the other wherever you like, another world included")
			.pointAt(util.vector().blockSurface(there, Direction.NORTH))
			.placeNearTarget();
		scene.idle(90);

		for (BlockPos link : new BlockPos[] { here, there })
			scene.overlay().showControls(util.vector().blockSurface(link, Direction.NORTH).add(0, 0.4, 0), Pointing.DOWN, 100)
				.rightClick().withItem(EnergisticsScenes.stack("quantum_entangled_singularity", 1));
		scene.overlay().showText(110)
			.attachKeyFrame()
			.text("Blow up a Singularity with an Ender Pearl beside it and it splits into two, entangled. Each chamber takes one of the pair")
			.pointAt(util.vector().blockSurface(there, Direction.WEST).add(-1, -0.5, 0))
			.placeNearTarget();
		scene.idle(120);

		for (BlockPos link : new BlockPos[] { here, there })
			for (int x = -1; x <= 1; x++)
				for (int y = -1; y <= 1; y++) {
					// its place: 32 the chamber, with its singularity; 16 a corner; and 64 for running
					tell(scene, link.offset(x, y, 0), (byte) (64 + (x == 0 && y == 0 ? 32 : x != 0 && y != 0 ? 16 : 0)));
					scene.world().modifyBlock(link.offset(x, y, 0), state -> set(state, "formed", "true"), false);
				}
		power(scene, moonCable, true);
		scene.idle(15);
		scene.overlay().showText(110)
			.attachKeyFrame()
			.colored(PonderPalette.GREEN)
			.text("Now it's one network, with 32 channels between the two. All you store on Earth is at hand on the moon")
			.pointAt(util.vector().of(1, 2, 2.8))
			.placeNearTarget();
		scene.idle(120);
		scene.overlay().showText(90)
			.attachKeyFrame()
			.colored(PonderPalette.RED)
			.text("Both ends have to stay powered and loaded. If one goes dark, so does the bridge")
			.pointAt(util.vector().blockSurface(there, Direction.NORTH))
			.placeNearTarget();
		scene.idle(100);
		scene.markAsFinished();
	}

	public static void tunnel(SceneBuilder builder, SceneBuildingUtil util) {
		PowerGridSceneBuilder scene = new PowerGridSceneBuilder(builder);
		scene.title("p2p_tunnel", "Running a pipe through a cable");
		scene.configureBasePlate(0, 0, 6);
		scene.scaleSceneView(0.9f);
		Scenery.showPlate(scene, util, "energistics/tunnel");
		scene.idle(5);

		BlockPos full = util.grid().at(5, 1, 3), empty = util.grid().at(0, 1, 3), in = util.grid().at(3, 1, 3);
		BlockPos out = util.grid().at(1, 1, 3), connector = util.grid().at(2, 1, 2), battery = util.grid().at(3, 1, 0);
		Selection pump = util.select().position(4, 1, 3), cog = util.select().fromTo(4, 1, 4, 5, 1, 4);
		scene.world().showSection(util.select().fromTo(1, 1, 3, 3, 2, 3), Direction.DOWN);
		scene.idle(5);
		scene.world().showSection(util.select().position(connector), Direction.SOUTH);
		scene.world().showSection(util.select().position(battery), Direction.DOWN);
		scene.idle(5);
		scene.electric().connect(battery, 0, connector, 0, DyeColor.RED);
		scene.electric().connect(battery, 1, connector, 1, DyeColor.BLACK);
		scene.idle(10);
		scene.overlay().showText(100)
			.attachKeyFrame()
			.text("A P2P Tunnel is a hole through a network: what goes in at one end comes straight out of the other, and is stored nowhere")
			.pointAt(util.vector().blockSurface(in, Direction.NORTH))
			.placeNearTarget();
		scene.idle(110);
		scene.overlay().showControls(util.vector().blockSurface(in, Direction.NORTH), Pointing.RIGHT, 60).rightClick()
			.withItem(EnergisticsScenes.item("esoterra_core:steel_fluid_pipe"));
		scene.overlay().showText(110)
			.attachKeyFrame()
			.text("Touch each end with what it should carry: a pipe for fluids, a funnel for items, a Device Connector for power, a lever for redstone")
			.pointAt(util.vector().blockSurface(in, Direction.NORTH))
			.placeNearTarget();
		scene.idle(120);
		scene.overlay().showControls(util.vector().blockSurface(in, Direction.NORTH), Pointing.RIGHT, 45).rightClick()
			.whileSneaking().withItem(EnergisticsScenes.stack("memory_card", 1));
		scene.idle(50);
		scene.overlay().showControls(util.vector().blockSurface(out, Direction.NORTH), Pointing.RIGHT, 45).rightClick()
			.withItem(EnergisticsScenes.stack("memory_card", 1));
		scene.overlay().showText(110)
			.attachKeyFrame()
			.text("Sneak and use a Memory Card on the way in, then use it on the way out. One way in can have several out")
			.pointAt(util.vector().blockSurface(out, Direction.NORTH))
			.placeNearTarget();
		scene.idle(120);

		scene.world().showSection(util.select().position(full).add(pump).add(cog), Direction.WEST);
		scene.world().showSection(util.select().position(empty), Direction.EAST);
		scene.idle(15);
		scene.world().setKineticSpeed(cog, 32);
		scene.world().setKineticSpeed(pump, -32);
		scene.world().modifyBlockEntityNBT(util.select().position(empty), FluidTankBlockEntity.class, nbt -> nbt.put(
			"TankContent", new FluidStack(ModFluids.molten(MoltenMetal.COPPER).source().get(), 6000).writeToNBT(new CompoundTag())));
		scene.idle(15);
		scene.overlay().showText(100)
			.attachKeyFrame()
			.colored(PonderPalette.GREEN)
			.text("However much flows, each end takes one channel")
			.pointAt(util.vector().centerOf(2, 2, 3))
			.placeNearTarget();
		scene.idle(110);
		scene.markAsFinished();
	}

	// ---- how that mod's blocks look

	/** Changes the look kept in the blocks at {@code where}: a machine's own, and a cable's and all its parts'. */
	static void look(CreateSceneBuilder scene, Selection where, Consumer<CompoundTag> change) {
		scene.world().modifyBlockEntityNBT(where, BlockEntity.class, nbt -> looks(nbt, change), true);
	}

	private static void looks(CompoundTag nbt, Consumer<CompoundTag> change) {
		for (String key : nbt.getAllKeys().toArray(String[]::new)) {
			if (!(nbt.get(key) instanceof CompoundTag inside))
				continue;
			if (key.equals("visual"))
				change.accept(inside);
			else
				looks(inside, change);
		}
	}

	/** Lights the blocks at {@code where}, or puts them out. */
	static void power(CreateSceneBuilder scene, Selection where, boolean on) {
		look(scene, where, visual -> {
			for (String lamp : new String[] { "powered", "online" })
				if (visual.contains(lamp))
					visual.putBoolean(lamp, on);
		});
	}

	/** Tells a block what its server would: that mod packs it in bytes. */
	static void tell(CreateSceneBuilder scene, BlockPos pos, byte... said) {
		scene.world().modifyBlockEntity(pos, BlockEntity.class, be -> {
			CompoundTag update = new CompoundTag();
			update.putByteArray("#upd", said);
			be.load(update);
		});
	}

	/** Sets a block's property by name, as the schematics do. */
	private static BlockState set(BlockState state, String property, String value) {
		Property<?> found = state.getBlock().getStateDefinition().getProperty(property);
		return found == null ? state : with(state, found, value);
	}

	private static <T extends Comparable<T>> BlockState with(BlockState state, Property<T> property, String value) {
		return property.getValue(value).map(v -> state.setValue(property, v)).orElse(state);
	}
}
