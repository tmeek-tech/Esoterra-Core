package com.mcremix.ponder;

import org.patryk3211.powergrid.ponder.base.PowerGridSceneBuilder;

import com.mcremix.arcfurnace.ArcFurnaceBlock;
import com.mcremix.arcfurnace.ArcFurnaceBlockEntity;
import com.mcremix.arcfurnace.ArcFurnaceLayout;
import com.mcremix.assembly.Blueprint;
import com.mcremix.cooling.WaterCoolerBlock;
import com.mcremix.fluids.Chemical;
import com.mcremix.registry.ModBlocks;
import com.mcremix.registry.ModFluids;
import com.mcremix.registry.ModItems;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;

import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * Ponder scenes for titanium: a titanium gearbox heating, tinting, burning and cooled, with the plating that takes the
 * same colours, and the Arc Furnace that makes its ingots. Nothing here is simulated: heat, tints and the arc are all
 * shown by hand.
 */
public class TitaniumScenes {

	public static void heat(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("titanium_heat", "Titanium's heat, colours and burning");
		scene.configureBasePlate(0, 0, 5);
		Scenery.showPlate(scene, util, "titanium/heat");
		scene.idle(5);

		BlockPos gearbox = util.grid().at(2, 1, 2);
		BlockPos cooler = util.grid().at(2, 2, 2);
		BlockPos planks = util.grid().at(2, 1, 0);
		BlockPos gap = util.grid().at(2, 1, 1);
		BlockPos[] shafts = { util.grid().at(1, 1, 2), util.grid().at(3, 1, 2), util.grid().at(4, 1, 2) };
		Selection line = util.select().fromTo(0, 1, 2, 4, 1, 2);
		Selection plating = util.select().fromTo(1, 1, 4, 4, 1, 4);
		Vec3 hot = util.vector().centerOf(gearbox);

		scene.world().showSection(line, Direction.DOWN);
		scene.idle(10);
		PonderParts.feedFrom(scene, util, gearbox, Direction.WEST);
		scene.world().setKineticSpeed(line, 128);
		scene.overlay().showText(100)
			.attachKeyFrame()
			.text("Titanium is the fastest material there is: its supports take up to 2048 RPM, under any load")
			.pointAt(util.vector().blockSurface(gearbox, Direction.WEST))
			.placeNearTarget();
		scene.idle(110);
		scene.overlay().showText(100)
			.text("The catch: like aluminium they warm as they turn, three times as much. Standing 1,000 °C, they need just twice the cooling. Bare, this gearbox holds only about 128 RPM")
			.pointAt(util.vector().topOf(gearbox))
			.placeNearTarget();
		scene.idle(110);

		scene.world().setKineticSpeed(line, 160);
		scene.overlay().showText(110)
			.attachKeyFrame()
			.text("Heat leaves colours on it, as on real titanium: past 400 °C the support turns gold, past 550 purple, past 700 blue")
			.pointAt(util.vector().blockSurface(gearbox, Direction.WEST))
			.placeNearTarget();
		for (String tint : new String[] { "gold_tinted_", "purple_tinted_", "blue_tinted_" }) {
			scene.idle(30);
			scene.world().setBlock(gearbox, PonderParts.part(tint + "titanium_gearbox", Axis.Y), false);
			PonderParts.feedFrom(scene, util, gearbox, Direction.WEST);
			scene.world().setKineticSpeed(line, 160);
		}
		scene.idle(50);

		scene.world().setKineticSpeed(line, 64);
		scene.overlay().showText(100)
			.text("The colour stays when it cools, a record of how hot it has run. Only hydrochloric acid strips it back to plain titanium")
			.pointAt(util.vector().topOf(gearbox))
			.placeNearTarget();
		scene.idle(50);
		scene.overlay().showControls(util.vector().topOf(gearbox), Pointing.DOWN, 30)
			.withItem(ModFluids.chemical(Chemical.HYDROCHLORIC_ACID).bucket().asStack());
		scene.idle(10);
		scene.effects().emitParticles(hot.add(0, .5, 0),
			scene.effects().simpleParticleEmitter(ParticleTypes.BUBBLE_POP, new Vec3(0, .05, 0)), 6, 1);
		scene.world().setBlock(gearbox, PonderParts.part("titanium_gearbox", Axis.Y), false);
		PonderParts.feedFrom(scene, util, gearbox, Direction.WEST);
		scene.world().setKineticSpeed(line, 64);
		scene.idle(60);

		scene.world().showSection(util.select().position(planks), Direction.DOWN);
		scene.idle(10);
		scene.world().setKineticSpeed(line, 512);
		scene.overlay().showText(70)
			.attachKeyFrame()
			.colored(PonderPalette.RED)
			.text("Past 1000 °C it burns, flaring white for a few seconds and setting anything flammable across the gap alight")
			.pointAt(util.vector().topOf(gearbox))
			.placeNearTarget();
		flare(scene, hot, 3);
		scene.world().setBlock(gap, Blocks.FIRE.defaultBlockState(), false);
		scene.world().showSection(util.select().position(gap), Direction.DOWN);
		flare(scene, hot, 3);
		scene.effects().emitParticles(hot, scene.effects().simpleParticleEmitter(ParticleTypes.CLOUD,
			new Vec3(0, .04, 0)), 8, 1);
		PonderParts.drop(scene, util, gearbox, ModItems.TITANIUM_DIOXIDE.asStack(4));
		for (BlockPos shaft : shafts)
			PonderParts.drop(scene, util, shaft, PonderParts.stack("titanium_shaft"));
		// the first text gone before the next comes up in its place
		scene.idle(20);
		scene.overlay().showText(100)
			.colored(PonderPalette.RED)
			.text("Then it crumbles into titanium dioxide, which works as rutile again. What it held drops unless another support has it")
			.pointAt(hot)
			.placeNearTarget();
		scene.idle(110);

		scene.world().setBlock(gap, Blocks.AIR.defaultBlockState(), false);
		scene.world().hideSection(util.select().position(planks), Direction.UP);
		scene.world().setBlock(gearbox, PonderParts.part("titanium_gearbox", Axis.Y), true);
		for (BlockPos shaft : shafts)
			scene.world().setBlock(shaft, PonderParts.part("titanium_shaft", Axis.X), true);
		scene.idle(10);
		scene.world().setBlock(cooler, ModBlocks.WATER_COOLER.getDefaultState()
			.setValue(WaterCoolerBlock.FACING, Direction.DOWN), false);
		scene.world().showSection(util.select().position(cooler), Direction.DOWN);
		scene.idle(10);
		PonderParts.feedFrom(scene, util, gearbox, Direction.WEST);
		scene.world().setKineticSpeed(line, 1024);
		scene.overlay().showText(110)
			.attachKeyFrame()
			.colored(PonderPalette.GREEN)
			.text("Cool it with water: a Water Cooler on water holds it to about 700 RPM, on cold water 1300, on coolant 1900. Top speed takes two coolers on coolant")
			.pointAt(util.vector().blockSurface(cooler, Direction.WEST))
			.placeNearTarget();
		scene.idle(120);
		scene.overlay().showText(100)
			.colored(PonderPalette.RED)
			.text("A Heat Sink is little use: it melts past 660 °C, so it holds titanium only to about 150 RPM, or 225 with a fan through it")
			.pointAt(util.vector().topOf(cooler))
			.placeNearTarget();
		scene.idle(110);

		scene.world().showSection(plating, Direction.DOWN);
		scene.idle(15);
		scene.overlay().showText(110)
			.attachKeyFrame()
			.text("Titanium plating, for building with, takes the same colours in a Furnace: gold at Hot, purple at Searing, blue at Blazing")
			.pointAt(util.vector().topOf(util.grid().at(2, 1, 4)))
			.placeNearTarget();
		scene.idle(120);
		scene.markAsFinished();
	}

	public static void arcFurnace(SceneBuilder builder, SceneBuildingUtil util) {
		PowerGridSceneBuilder scene = new PowerGridSceneBuilder(builder);
		scene.title("arc_furnace", "Melting titanium in the Arc Furnace");
		scene.configureBasePlate(0, 0, 7);
		scene.scaleSceneView(0.7f);
		Scenery.showPlate(scene, util, "arc_furnace/intro");
		scene.idle(5);

		// the furnace faces north, its lowest north-west corner at (2, 1, 2): its core, the transformer, is the top of
		// its back east corner, and its vessel's middle block is a block in and up
		BlockPos core = util.grid().at(4, 4, 4);
		BlockPos vessel = util.grid().at(3, 2, 3);
		Selection furnace = util.select().fromTo(2, 1, 2, 4, 4, 4);
		Selection coreBlock = util.select().position(core);
		BlockPos depot = util.grid().at(3, 1, 1);
		BlockPos source = util.grid().at(5, 1, 5);
		Selection pipe = util.select().fromTo(0, 2, 3, 1, 2, 3);
		Vec3 front = util.vector().of(3.5, 2.75, 2.3);
		Vec3 clamps = util.vector().of(3.5, 4.4, 3.5);
		Vec3 roof = util.vector().of(3.5, 3.7, 3.5);

		// built a block at a time (0.70.0): the deck, the girders and the casing, then the transformer core
		Blueprint blueprint = ArcFurnaceLayout.BLUEPRINT;
		BlockPos origin = util.grid().at(2, 1, 2);
		Assembling.unform(scene, blueprint, origin, Direction.NORTH);
		for (int y = 0; y < 4; y++) {
			scene.world().showSection(Assembling.layer(util, blueprint, origin, Direction.NORTH, y,
				ArcFurnaceLayout.CORE), Direction.DOWN);
			scene.idle(8);
		}
		scene.idle(7);
		scene.overlay().showText(90)
			.attachKeyFrame()
			.text("It goes up a block at a time: an industrial iron deck, girder posts and gantry, and copper casing round where the vessel goes")
			.pointAt(front)
			.placeNearTarget();
		scene.idle(100);
		scene.overlay().showControls(util.vector().topOf(core.below()), Pointing.DOWN, 30)
			.rightClick()
			.withItem(new ItemStack(ArcFurnaceLayout.transformerCore()));
		scene.idle(10);
		scene.world().showSection(coreBlock, Direction.DOWN);
		scene.idle(15);
		Assembling.form(scene, blueprint, origin, Direction.NORTH, furnace);
		scene.idle(10);
		scene.overlay().showText(100)
			.attachKeyFrame()
			.text("A Transformer Core on the gantry's back corner finishes it, though any block can go in last. Molten titanium eats any crucible, so it melts in a water-cooled copper vessel")
			.pointAt(front)
			.placeNearTarget();
		scene.idle(110);

		for (int count = 1; count <= ArcFurnaceBlockEntity.ELECTRODES; count++) {
			int fitted = count;
			scene.overlay().showControls(clamps, Pointing.DOWN, 15)
				.rightClick()
				.withItem(ModItems.CARBON_ELECTRODE.asStack());
			scene.idle(8);
			scene.world().modifyBlockEntityNBT(coreBlock, ArcFurnaceBlockEntity.class, nbt -> electrodes(nbt, fitted));
			scene.idle(10);
		}
		scene.overlay().showText(90)
			.attachKeyFrame()
			.text("Fit a Carbon Electrode in each of its three clamps, by hand or by funnel or arm on any of its blocks")
			.pointAt(clamps)
			.placeNearTarget();
		scene.idle(100);

		// the source and its wires are behind the furnace from the front: turned round to see them
		scene.rotateCameraY(180);
		scene.idle(25);
		scene.world().showSection(util.select().position(source), Direction.DOWN);
		scene.idle(15);
		scene.electric().connect(source, 0, core, 0, DyeColor.ORANGE);
		scene.idle(10);
		scene.electric().connect(source, 1, core, 1, DyeColor.ORANGE);
		scene.idle(15);
		scene.overlay().showText(110)
			.attachKeyFrame()
			.text("Wire the transformer's two terminals across a Power Grid source, either way round. The arc is a quarter-ohm load: 20 V drives 80 A, 1.6 kW")
			.pointAt(util.vector().topOf(core))
			.placeNearTarget();
		scene.idle(120);
		scene.rotateCameraY(-180);
		scene.idle(25);
		scene.overlay().showText(100)
			.colored(PonderPalette.RED)
			.text("It melts nothing under 400 W, and sheds only 150 W by itself, so run dry it soon overheats")
			.pointAt(front)
			.placeNearTarget();
		scene.idle(110);

		scene.world().showSection(pipe, Direction.EAST);
		scene.idle(15);
		scene.overlay().showText(100)
			.attachKeyFrame()
			.colored(PonderPalette.GREEN)
			.text("Pipe water, cold water or coolant into any side. Its jacket carries off about 2.5 kW on water and hands the water back warm")
			.pointAt(util.vector().blockSurface(util.grid().at(1, 2, 3), Direction.WEST))
			.placeNearTarget();
		scene.idle(110);

		scene.overlay().showControls(front, Pointing.DOWN, 30)
			.rightClick()
			.withItem(ModItems.TITANIUM_SPONGE.asStack(8));
		scene.idle(10);
		scene.world().modifyBlockEntityNBT(coreBlock, ArcFurnaceBlockEntity.class,
			nbt -> nbt.putInt("Status", ArcFurnaceBlockEntity.Status.WORKING.ordinal()));
		scene.world().modifyBlock(core, s -> s.setValue(ArcFurnaceBlock.LIT, true), false);
		scene.world().modifyBlock(vessel, s -> s.setValue(ArcFurnaceBlock.LIT, true), false);
		scene.overlay().showText(90)
			.attachKeyFrame()
			.text("Load sponge by hand, funnel or arm. Each takes 16 kJ to melt")
			.pointAt(roof)
			.placeNearTarget();
		scene.idle(100);

		scene.world().showSection(util.select().position(depot), Direction.DOWN);
		scene.idle(15);
		scene.world().modifyBlockEntityNBT(coreBlock, ArcFurnaceBlockEntity.class, nbt -> {
			nbt.putInt("Status", ArcFurnaceBlockEntity.Status.POURING.ordinal());
			nbt.putInt("Pour", 0);
			nbt.put("Pouring", ModItems.TITANIUM_INGOT.asStack(12).save(new CompoundTag()));
		});
		scene.world().modifyBlock(core, s -> s.setValue(ArcFurnaceBlock.LIT, false), false);
		scene.world().modifyBlock(vessel, s -> s.setValue(ArcFurnaceBlock.LIT, false), false);
		scene.overlay().showText(110)
			.attachKeyFrame()
			.text("With 16 made or nothing left to melt, it tips and pours onto a depot, belt or chest under its spout. Funnels can pull from any side too")
			.pointAt(util.vector().topOf(depot))
			.placeNearTarget();
		scene.idle(ArcFurnaceBlockEntity.POUR_LANDS);
		scene.world().createItemOnBeltLike(depot, Direction.UP, ModItems.TITANIUM_INGOT.asStack(12));
		scene.idle(120 - ArcFurnaceBlockEntity.POUR_LANDS);

		scene.world().modifyBlockEntityNBT(coreBlock, ArcFurnaceBlockEntity.class, nbt -> {
			nbt.putInt("Status", ArcFurnaceBlockEntity.Status.NO_ELECTRODES.ordinal());
			electrodes(nbt, 2);
		});
		scene.overlay().showText(100)
			.colored(PonderPalette.RED)
			.text("All three electrodes burn away as it works, 240 kJ each. When one's gone, the arc goes out until you fit another")
			.pointAt(clamps)
			.placeNearTarget();
		scene.idle(110);
		scene.markAsFinished();
	}

	/** The furnace's clamps holding {@code count} new electrodes, west first. */
	private static void electrodes(CompoundTag nbt, int count) {
		ListTag list = new ListTag();
		for (int i = 0; i < ArcFurnaceBlockEntity.ELECTRODES; i++)
			list.add((i < count ? ModItems.CARBON_ELECTRODE.asStack() : ItemStack.EMPTY).save(new CompoundTag()));
		nbt.put("Electrodes", list);
	}

	/** A white-hot spray of sparks and white smoke, for {@code cycles} half-seconds. */
	private static void flare(CreateSceneBuilder scene, Vec3 at, int cycles) {
		for (int i = 0; i < cycles; i++) {
			scene.effects().emitParticles(at, scene.effects().simpleParticleEmitter(ParticleTypes.END_ROD,
				new Vec3(0, .08, 0)), 4, 1);
			scene.effects().emitParticles(at.add(0, .3, 0), scene.effects().simpleParticleEmitter(ParticleTypes.CLOUD,
				new Vec3(0, .02, 0)), 1, 1);
			scene.idle(10);
		}
	}
}
