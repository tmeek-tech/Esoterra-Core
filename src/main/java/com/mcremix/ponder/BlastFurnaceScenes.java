package com.mcremix.ponder;

import com.mcremix.assembly.Blueprint;
import com.mcremix.blastfurnace.BessemerConverterBlockEntity;
import com.mcremix.blastfurnace.BlastFurnaceBlockEntity;
import com.mcremix.blastfurnace.BlastFurnaceSection;
import com.mcremix.blastfurnace.BlastFurnaceSectionBlock;
import com.mcremix.blastfurnace.HotBlastStove;
import com.mcremix.blastfurnace.HotBlastStoveBlock;
import com.mcremix.blastfurnace.HotBlastStoveBlockEntity;
import com.mcremix.fluids.Chemical;
import com.mcremix.fluids.FluidPartMaterial;
import com.mcremix.fluids.MoltenMetal;
import com.mcremix.registry.ModBlastFurnace;
import com.mcremix.registry.ModBlocks;
import com.mcremix.registry.ModFluidBlocks;
import com.mcremix.registry.ModFluids;
import com.mcremix.registry.ModItems;
import com.mcremix.registry.ModOres;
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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.fluids.FluidStack;

/**
 * Ponder scenes for the blast furnace (0.53.0): stacking and running one on cold blast from a fan, heating its blast in
 * a hot blast stove, cracking gas in one shut stove (0.142.0), and blowing its pig iron into steel in a Bessemer
 * converter; since 0.63.0 the furnace and the
 * stove go up a block at a time, of (stone) bricks, steel casing, steel pipes and the like since 0.70.0
 * ({@link Assembling}). Only the server smelts, burns and blows, so each scene sets what the blocks hold and show; a
 * converter tips by itself as its shaft turns.
 */
public class BlastFurnaceScenes {
	/** A depot's top, where a stream lands. */
	private static final float DEPOT_TOP = 1 + 13 / 16f;

	public static void intro(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("blast_furnace", "Smelting pig iron in a Blast Furnace");
		scene.configureBasePlate(0, 0, 9);
		// small and low, so its top, where the charge goes in and the gas flares, is clear of the title
		scene.scaleSceneView(0.55f);
		scene.setSceneOffsetY(-1.5f);
		Scenery.showPlate(scene, util, "blast_furnace/intro");
		scene.idle(5);

		// the furnace faces north, its hearth's lowest north-west corner at (3, 1, 3)
		BlockPos core = util.grid().at(4, 2, 4);
		BlockPos boshMiddle = util.grid().at(4, 3, 4);
		Selection coreBlock = util.select().position(core);
		BlockPos runnerDepot = util.grid().at(4, 1, 2);
		BlockPos slagDepot = util.grid().at(2, 1, 4);
		BlockPos fan = util.grid().at(2, 3, 3);
		Selection drive = util.select().fromTo(0, 3, 3, 2, 3, 3);
		Vec3 taphole = util.vector().of(4.5, 2.4, 3);
		Vec3 notch = util.vector().of(3, 2.3, 4.5);
		Vec3 mouth = util.vector().of(4.5, 7.05, 4.5);

		// the hearth built a block at a time (0.70.0): its stone brick floor, a ring of steel casing, then a crucible
		// in the middle, and the rest over it, each section forming as its last block goes in
		Blueprint hearth = BlastFurnaceSection.blueprint(BlastFurnaceSection.Kind.HEARTH);
		BlockPos hearthAt = util.grid().at(3, 1, 3);
		Assembling.unform(scene, hearth, hearthAt, Direction.NORTH);
		BlastFurnaceSection.Kind[] above = { BlastFurnaceSection.Kind.BOSH, BlastFurnaceSection.Kind.STACK,
			BlastFurnaceSection.Kind.STACK, BlastFurnaceSection.Kind.TOP };
		for (int i = 0; i < above.length; i++)
			Assembling.unform(scene, BlastFurnaceSection.blueprint(above[i]), hearthAt.above(2 + i), Direction.NORTH);
		scene.world().showSection(Assembling.layer(util, hearth, hearthAt, Direction.NORTH, 0), Direction.DOWN);
		scene.idle(10);
		scene.world().showSection(Assembling.layer(util, hearth, hearthAt, Direction.NORTH, 1, BlastFurnaceSection.CORE),
			Direction.DOWN);
		scene.idle(15);
		scene.overlay().showControls(util.vector().topOf(core.below()), Pointing.DOWN, 30)
			.rightClick()
			.withItem(ModBlocks.CRUCIBLE.asStack());
		scene.idle(10);
		scene.world().showSection(coreBlock, Direction.DOWN);
		scene.idle(15);
		Assembling.form(scene, hearth, hearthAt, Direction.NORTH, util.select().fromTo(3, 1, 3, 5, 2, 5));
		scene.idle(10);
		scene.overlay().showText(100)
			.attachKeyFrame()
			.text("A Blast Furnace goes up in sections. First the hearth: a stone brick floor, then a crucible ringed in steel casing. Its taphole faces whoever sets the last block")
			.pointAt(taphole)
			.placeNearTarget();
		scene.idle(110);

		for (int i = 0; i < above.length; i++) {
			BlockPos at = hearthAt.above(2 + i);
			scene.world().showSection(Assembling.layer(util, BlastFurnaceSection.blueprint(above[i]), at,
				Direction.NORTH, 0), Direction.DOWN);
			scene.idle(10);
			Assembling.form(scene, BlastFurnaceSection.blueprint(above[i]), at, Direction.NORTH,
				util.select().fromTo(3, at.getY(), 3, 5, at.getY(), 5));
			scene.idle(5);
		}
		scene.idle(10);
		scene.overlay().showText(100)
			.attachKeyFrame()
			.text("On it, a bosh of steel pipes, one to four rings of stone brick and casing, and a casing top round a hopper. Each ring past the first gets half an ore more from every coke")
			.pointAt(util.vector().blockSurface(util.grid().at(3, 4, 4), Direction.WEST))
			.placeNearTarget();
		scene.idle(110);

		scene.world().showSection(util.select().position(4, 7, 4), Direction.DOWN);
		scene.idle(10);
		Vec3 top = util.vector().topOf(util.grid().at(4, 6, 4));
		scene.overlay().showControls(top, Pointing.DOWN, 25).withItem(ModOres.HEMATITE.asStack());
		scene.idle(30);
		scene.overlay().showControls(top, Pointing.DOWN, 25).withItem(ModItems.COAL_COKE.asStack());
		scene.idle(30);
		scene.overlay().showText(100)
			.attachKeyFrame()
			.text("Charge ore, coke and flux in at the top. Flux is limestone, calcite, chalk or quicklime, one for every two ores")
			.pointAt(top)
			.placeNearTarget();
		scene.idle(110);

		scene.overlay().showControls(taphole, Pointing.DOWN, 30).rightClick().withItem(new ItemStack(Items.FLINT_AND_STEEL));
		scene.idle(10);
		scene.world().modifyBlockEntityNBT(coreBlock, BlastFurnaceBlockEntity.class, nbt -> nbt.putBoolean("Lit", true));
		lit(scene, core, boshMiddle, true);
		scene.overlay().showText(80)
			.attachKeyFrame()
			.text("Light it with flint and steel once it holds coke. A shovel puts it out")
			.pointAt(taphole)
			.placeNearTarget();
		scene.idle(90);

		scene.world().showSection(util.select().fromTo(0, 1, 3, 2, 3, 3), Direction.EAST);
		scene.idle(15);
		scene.world().setKineticSpeed(drive, 64);
		scene.world().modifyBlockEntityNBT(coreBlock, BlastFurnaceBlockEntity.class, nbt -> {
			nbt.putInt("Status", BlastFurnaceBlockEntity.Status.WORKING.ordinal());
			nbt.putFloat("Blast", 4);
		});
		scene.overlay().showText(110)
			.attachKeyFrame()
			.text("Now it wants a blast. An encased fan on the bosh blows in 1 mB of air a tick for every 16 RPM, and the blast sets the pace")
			.pointAt(util.vector().blockSurface(fan, Direction.WEST))
			.placeNearTarget();
		scene.idle(120);

		ItemStack mold = ModBlocks.SAND_INGOT_MOLD.asStack();
		scene.world().showSection(util.select().position(runnerDepot), Direction.DOWN);
		scene.idle(10);
		scene.world().createItemOnBeltLike(runnerDepot, Direction.UP, mold);
		scene.idle(15);
		tap(scene, coreBlock, true);
		scene.overlay().showText(100)
			.attachKeyFrame()
			.text("Pig iron pools in the hearth and runs from the taphole once something under the runner takes it: molds, a crucible or a converter")
			.pointAt(util.vector().topOf(runnerDepot))
			.placeNearTarget();
		scene.idle(6);
		ItemStack filling = mold.copy();
		ModBlocks.SAND_INGOT_MOLD.get().item().fill(filling, MoltenMetal.PIG_IRON, 45);
		swap(scene, runnerDepot, filling);
		scene.idle(6);
		ItemStack full = mold.copy();
		ModBlocks.SAND_INGOT_MOLD.get().item().fill(full, MoltenMetal.PIG_IRON, MoltenMetal.INGOT);
		swap(scene, runnerDepot, full);
		tap(scene, coreBlock, false);
		scene.idle(60);
		swap(scene, runnerDepot, ModItems.PIG_IRON.asStack());
		scene.idle(38);

		scene.world().showSection(util.select().position(slagDepot), Direction.DOWN);
		scene.idle(15);
		scene.world().createItemOnBeltLike(slagDepot, Direction.UP, ModItems.SLAG.asStack(2));
		scene.overlay().showText(90)
			.attachKeyFrame()
			.text("Slag leaves by the notch on its side, onto a depot, belt or chest under the trough")
			.pointAt(notch)
			.placeNearTarget();
		scene.idle(100);

		// the chute off the top, so the gas burning at the hopper's mouth shows
		scene.world().hideSection(util.select().position(4, 7, 4), Direction.UP);
		scene.idle(15);
		scene.world().modifyBlockEntityNBT(coreBlock, BlastFurnaceBlockEntity.class, nbt -> nbt.putBoolean("Flaring", true));
		scene.overlay().showText(110)
			.attachKeyFrame()
			.colored(PonderPalette.RED)
			.text("Every mB of blast leaves the top as a mB of top gas. Pipe it off the middle of a side, or it burns off at the hopper")
			.pointAt(mouth)
			.placeNearTarget();
		scene.idle(120);
		scene.markAsFinished();
	}

	public static void stove(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("hot_blast_stove", "Heating the blast in a Hot Blast Stove");
		scene.configureBasePlate(0, 0, 9);
		scene.scaleSceneView(0.6f);
		scene.setSceneOffsetY(-0.5f);
		Scenery.showPlate(scene, util, "blast_furnace/stove");
		scene.idle(5);

		// the furnace from (4, 1, 2), its bosh at y 3; the stove faced west from (1, 1, 5), its core at (1, 1, 6)
		BlockPos core = util.grid().at(5, 2, 3);
		BlockPos boshMiddle = util.grid().at(5, 3, 3);
		Selection coreBlock = util.select().position(core);
		BlockPos stoveCore = util.grid().at(1, 1, 6);
		Selection stoveBase = util.select().fromTo(1, 1, 5, 2, 1, 6);
		Selection stoveCoreBlock = util.select().position(stoveCore);
		Selection gas = util.select().fromTo(2, 1, 3, 3, 6, 3).substract(util.select().fromTo(3, 1, 3, 3, 5, 3))
			.add(util.select().position(2, 1, 4));
		Selection blast = util.select().fromTo(3, 1, 4, 3, 3, 5).substract(util.select().position(3, 2, 5))
			.substract(util.select().position(3, 3, 5));
		Selection fan = util.select().fromTo(1, 1, 7, 1, 1, 8);
		Vec3 burner = util.vector().of(0.8, 1.4, 6);

		scene.world().showSection(util.select().fromTo(4, 1, 2, 6, 6, 4).add(util.select().position(5, 1, 1))
			.add(util.select().position(3, 1, 3)), Direction.DOWN);
		scene.idle(15);
		// the stove built a block at a time (0.70.0): a stone brick plinth with a steel pipe at its corner, then a
		// column of steel casing, its cone's room left clear
		Blueprint stove = HotBlastStove.BLUEPRINT;
		BlockPos stoveAt = util.grid().at(1, 1, 5);
		Assembling.unform(scene, stove, stoveAt, Direction.WEST);
		scene.world().showSection(Assembling.layer(util, stove, stoveAt, Direction.WEST, 0, HotBlastStove.CORE),
			Direction.DOWN);
		scene.idle(8);
		scene.overlay().showControls(util.vector().topOf(stoveCore.below()), Pointing.DOWN, 20)
			.rightClick()
			.withItem(new ItemStack(ModFluidBlocks.pipe(FluidPartMaterial.STEEL).get()));
		scene.idle(8);
		scene.world().showSection(stoveCoreBlock, Direction.DOWN);
		scene.idle(8);
		for (int y = 1; y < HotBlastStove.HEIGHT - 1; y++) {
			scene.world().showSection(Assembling.layer(util, stove, stoveAt, Direction.WEST, y), Direction.DOWN);
			scene.idle(6);
		}
		Assembling.form(scene, stove, stoveAt, Direction.WEST, util.select().fromTo(1, 1, 5, 2, 7, 6));
		// the room left clear over the casing, where the formed stove's top layer draws its cone (0.147.0; a dome from 0.105.0)
		scene.world().showSection(Assembling.layer(util, stove, stoveAt, Direction.WEST, HotBlastStove.HEIGHT - 1),
			Direction.DOWN);
		scene.idle(15);
		scene.overlay().showText(100)
			.attachKeyFrame()
			.text("Hot blast doubles a furnace's pace on the same coke. A Hot Blast Stove makes it: a stone brick plinth with a steel pipe at one corner, five courses of steel casing above")
			.pointAt(util.vector().of(0.8, 4, 6))
			.placeNearTarget();
		scene.idle(110);

		scene.world().showSection(gas, Direction.DOWN);
		scene.idle(15);
		scene.overlay().showText(100)
			.attachKeyFrame()
			.text("Pipe it something to burn: the furnace's own top gas, or hydrogen, fuel gas or ethylene, into any side of its plinth")
			.pointAt(util.vector().blockSurface(util.grid().at(2, 1, 4), Direction.WEST))
			.placeNearTarget();
		scene.idle(110);

		scene.overlay().showControls(burner, Pointing.DOWN, 30).rightClick().withItem(new ItemStack(Items.FLINT_AND_STEEL));
		scene.idle(10);
		scene.world().modifyBlockEntityNBT(stoveCoreBlock, HotBlastStoveBlockEntity.class, nbt -> {
			nbt.putBoolean("Lit", true);
			nbt.putFloat("Bricks", 400);
			nbt.putInt("Burnt", HotBlastStoveBlockEntity.BURN_RATE);
		});
		scene.world().modifyBlocks(stoveBase, s -> s.setValue(HotBlastStoveBlock.LIT, true), false);
		scene.overlay().showText(80)
			.attachKeyFrame()
			.text("Light it with flint and steel. Burning heats its checker bricks, up to 1,300 °C")
			.pointAt(burner)
			.placeNearTarget();
		scene.idle(90);

		scene.world().showSection(fan, Direction.NORTH);
		scene.idle(15);
		scene.world().setKineticSpeed(fan, -64);
		scene.world().modifyBlockEntityNBT(stoveCoreBlock, HotBlastStoveBlockEntity.class,
			nbt -> nbt.putFloat("Bricks", 1000));
		scene.overlay().showText(100)
			.attachKeyFrame()
			.text("A fan against the plinth blows air through it. Once the bricks pass 900 °C, it comes out as hot blast")
			.pointAt(util.vector().blockSurface(util.grid().at(1, 1, 7), Direction.WEST))
			.placeNearTarget();
		scene.idle(110);

		scene.world().showSection(blast, Direction.DOWN);
		scene.idle(15);
		scene.world().modifyBlockEntityNBT(stoveCoreBlock, HotBlastStoveBlockEntity.class,
			nbt -> nbt.putInt("Blown", HotBlastStoveBlockEntity.BLOW_RATE));
		scene.world().modifyBlockEntityNBT(coreBlock, BlastFurnaceBlockEntity.class, nbt -> {
			nbt.putBoolean("Lit", true);
			nbt.putInt("Status", BlastFurnaceBlockEntity.Status.WORKING.ordinal());
			nbt.putFloat("Blast", 4);
			nbt.putFloat("Hot", 4);
		});
		lit(scene, core, boshMiddle, true);
		scene.overlay().showText(100)
			.attachKeyFrame()
			.colored(PonderPalette.GREEN)
			.text("Hot blast is Searing, so only steel pipes and pumps carry it. Pipe it into the bosh")
			.pointAt(util.vector().blockSurface(util.grid().at(3, 3, 4), Direction.WEST))
			.placeNearTarget();
		scene.idle(110);

		scene.overlay().showText(100)
			.attachKeyFrame()
			.text("Out of gas, the flame goes out, but bricks still over 600 °C light the next gas by themselves")
			.pointAt(burner)
			.placeNearTarget();
		scene.idle(110);
		scene.markAsFinished();
	}

	/**
	 * A stove's second trade (0.142.0), the thermal black process: shut by a redstone signal, its hot checker bricks
	 * crack methane or fuel gas into hydrogen, drawn off under its plinth, and carbon black, which a hopper under it
	 * takes; cracking cools the bricks, and with the signal gone the hot bricks light its burner again. The stove stands
	 * a block up (blast_furnace/thermal_black), so its plinth can be drawn from below.
	 */
	public static void thermalBlack(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("hot_blast_stove_thermal_black", "Cracking gas in a Hot Blast Stove");
		scene.configureBasePlate(0, 0, 7);
		// small and low enough that the stove, a block up, clears the top
		scene.scaleSceneView(0.57f);
		scene.setSceneOffsetY(-1.25f);
		Scenery.showPlate(scene, util, "blast_furnace/thermal_black");
		scene.idle(5);

		// the stove faced west from (1, 2, 4), its core at (1, 2, 5) and its burner in the middle of its west side
		Selection stove = util.select().fromTo(1, 2, 4, 2, 8, 5);
		Selection base = util.select().fromTo(1, 2, 4, 2, 2, 5);
		Selection core = util.select().position(1, 2, 5);
		Selection supports = util.select().position(1, 1, 4).add(util.select().position(2, 1, 5));
		Selection methane = util.select().fromTo(3, 1, 5, 5, 2, 5);
		Selection methanePump = util.select().position(4, 1, 5);
		BlockPos leverAt = util.grid().at(0, 2, 4);
		Selection lever = util.select().position(leverAt);
		Selection hydrogen = util.select().fromTo(2, 1, 2, 2, 1, 4).add(util.select().position(2, 2, 2));
		Selection hydrogenPump = util.select().position(2, 1, 3);
		BlockPos hydrogenTank = util.grid().at(2, 1, 2);
		Selection hopper = util.select().fromTo(0, 1, 5, 1, 1, 5);
		Vec3 burner = util.vector().of(0.8, 2.4, 5);
		Vec3 side = util.vector().of(0.8, 5, 5);

		scene.world().showSection(supports, Direction.DOWN);
		scene.world().showSection(stove, Direction.DOWN);
		scene.idle(10);
		scene.world().showSection(methane, Direction.WEST);
		scene.idle(15);
		scene.world().setKineticSpeed(methanePump, 32);
		stoveAt(scene, core, base, true, false, 1300, 0);
		scene.overlay().showText(100)
			.attachKeyFrame()
			.text("A Hot Blast Stove has a second trade: its hot bricks crack methane or fuel gas into hydrogen and carbon black")
			.pointAt(side)
			.placeNearTarget();
		scene.idle(110);

		scene.world().showSection(lever, Direction.EAST);
		scene.idle(15);
		scene.overlay().showControls(util.vector().blockSurface(leverAt, Direction.WEST), Pointing.LEFT, 20)
			.rightClick();
		scene.idle(5);
		scene.world().toggleRedstonePower(lever);
		scene.effects().indicateRedstone(leverAt);
		stoveAt(scene, core, base, false, true, 1300, HotBlastStoveBlockEntity.CRACK_RATE);
		scene.overlay().showText(100)
			.attachKeyFrame()
			.colored(PonderPalette.RED)
			.text("A redstone signal shuts its burner and air. Bricks over 900 °C then crack the gas instead of burning it")
			.pointAt(burner)
			.placeNearTarget();
		scene.idle(110);

		scene.world().showSection(hydrogen, Direction.DOWN);
		scene.idle(15);
		scene.world().setKineticSpeed(hydrogenPump, 32);
		scene.overlay().showText(90)
			.attachKeyFrame()
			.text("Each mB cracked gives 2 mB of hydrogen, drawn off only from under the plinth")
			.pointAt(util.vector().blockSurface(util.grid().at(2, 1, 4), Direction.WEST))
			.placeNearTarget();
		for (int step = 1; step <= 5; step++) {
			setTank(scene, util, hydrogenTank, Chemical.HYDROGEN.stack(step * 2000));
			scene.idle(20);
		}

		scene.world().showSection(hopper, Direction.DOWN);
		scene.idle(15);
		scene.overlay().showControls(util.vector().topOf(util.grid().at(0, 1, 5)), Pointing.DOWN, 50)
			.withItem(ModItems.CARBON_BLACK.asStack());
		scene.overlay().showText(100)
			.attachKeyFrame()
			.text("Every 250 mB leaves a Carbon Black. A hopper under the plinth takes it, or an empty hand does")
			.pointAt(util.vector().blockSurface(util.grid().at(1, 1, 5), Direction.WEST))
			.placeNearTarget();
		scene.idle(60);
		setTank(scene, util, hydrogenTank, Chemical.HYDROGEN.stack(12000));
		scene.idle(50);

		stoveAt(scene, core, base, false, true, 900, 0);
		scene.overlay().showText(80)
			.attachKeyFrame()
			.text("Cracking cools the bricks. Under 900 °C it stops")
			.pointAt(side)
			.placeNearTarget();
		scene.idle(90);

		scene.overlay().showControls(util.vector().blockSurface(leverAt, Direction.WEST), Pointing.LEFT, 20)
			.rightClick();
		scene.idle(5);
		scene.world().toggleRedstonePower(lever);
		scene.effects().indicateRedstone(leverAt);
		stoveAt(scene, core, base, true, false, 900, 0);
		scene.overlay().showText(90)
			.attachKeyFrame()
			.colored(PonderPalette.GREEN)
			.text("Cut the signal and the hot bricks light the burner again, to heat back up")
			.pointAt(burner)
			.placeNearTarget();
		scene.idle(100);
		scene.overlay().showText(100)
			.attachKeyFrame()
			.text("A comparator against the stove reads how hot its bricks are, so redstone can switch it back and forth")
			.pointAt(side)
			.placeNearTarget();
		scene.idle(110);
		scene.markAsFinished();
	}

	public static void converter(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("bessemer_converter", "Blowing steel in a Bessemer Converter");
		scene.configureBasePlate(0, 0, 7);
		scene.scaleSceneView(0.75f);
		scene.setSceneOffsetY(-0.5f);
		Scenery.showPlate(scene, util, "blast_furnace/converter");
		scene.idle(5);

		// the converter faces north on a stand, its shaft into its west side, its wind box on its east
		BlockPos converter = util.grid().at(3, 2, 3);
		Selection vessel = util.select().position(converter);
		Selection shaft = util.select().fromTo(1, 2, 3, 2, 2, 3);
		Selection fan = util.select().fromTo(4, 2, 3, 5, 2, 3);
		BlockPos depot = util.grid().at(3, 1, 2);
		Vec3 mouth = util.vector().of(3.5, 3, 3.5);

		scene.world().showSection(util.select().fromTo(1, 1, 3, 5, 1, 3), Direction.UP);
		scene.idle(10);
		scene.world().showSection(vessel, Direction.DOWN);
		scene.idle(20);
		scene.overlay().showText(100)
			.attachKeyFrame()
			.text("A Bessemer Converter blows pig iron into steel by burning the carbon out of it. That burning keeps it molten: no fuel needed")
			.pointAt(mouth)
			.placeNearTarget();
		scene.idle(110);

		scene.overlay().showControls(mouth, Pointing.DOWN, 30).rightClick()
			.withItem(ModFluids.molten(MoltenMetal.PIG_IRON).bucket().asStack());
		scene.idle(10);
		metal(scene, vessel, BessemerConverterBlockEntity.HOLDS, 0, BessemerConverterBlockEntity.Blast.NONE);
		scene.overlay().showText(80)
			.attachKeyFrame()
			.text("Fill it upright, 18 ingots at most: from a taphole, a crucible or a bucket")
			.pointAt(mouth)
			.placeNearTarget();
		scene.idle(90);

		scene.world().showSection(fan, Direction.WEST);
		scene.idle(15);
		scene.world().setKineticSpeed(fan, -64);
		metal(scene, vessel, BessemerConverterBlockEntity.HOLDS, 0, BessemerConverterBlockEntity.Blast.AIR);
		scene.overlay().showText(100)
			.attachKeyFrame()
			.text("Blow air through it: a fan into its wind box, or air piped in. 250 mB of air turns an ingot to steel")
			.pointAt(util.vector().blockSurface(util.grid().at(4, 2, 3), Direction.NORTH))
			.placeNearTarget();
		for (int step = 1; step <= 4; step++) {
			scene.idle(25);
			int steel = BessemerConverterBlockEntity.HOLDS * step / 4;
			metal(scene, vessel, BessemerConverterBlockEntity.HOLDS - steel, steel,
				step < 4 ? BessemerConverterBlockEntity.Blast.AIR : BessemerConverterBlockEntity.Blast.NONE);
		}
		scene.world().setKineticSpeed(fan, 0);
		scene.idle(10);
		scene.overlay().showText(80)
			.colored(PonderPalette.GREEN)
			.text("Piped oxygen does it with 50 mB, five times as fast")
			.pointAt(util.vector().blockSurface(util.grid().at(4, 2, 3), Direction.NORTH))
			.placeNearTarget();
		scene.idle(90);

		ItemStack mold = ModBlocks.SAND_INGOT_MOLD.asStack();
		scene.world().showSection(util.select().position(depot), Direction.DOWN);
		scene.idle(10);
		scene.world().createItemOnBeltLike(depot, Direction.UP, mold);
		scene.world().showSection(shaft, Direction.EAST);
		scene.idle(15);
		// at 32 RPM it tips 2.4 degrees a tick: 38 ticks leave it on its side, pouring
		scene.world().setKineticSpeed(shaft.add(vessel), -32);
		scene.overlay().showText(100)
			.attachKeyFrame()
			.text("Turn its shaft to tip it, as a crucible tips. It pours its steel first, onto molds, a crucible or the ground")
			.pointAt(util.vector().centerOf(util.grid().at(2, 2, 3)))
			.placeNearTarget();
		scene.idle(38);
		scene.world().setKineticSpeed(shaft.add(vessel), 0);
		scene.world().modifyBlockEntityNBT(vessel, BessemerConverterBlockEntity.class, nbt -> {
			nbt.put("Pouring", MoltenMetal.STEEL.stack(1).writeToNBT(new CompoundTag()));
			nbt.putFloat("StreamBottom", DEPOT_TOP);
		});
		scene.idle(6);
		ItemStack filling = mold.copy();
		ModBlocks.SAND_INGOT_MOLD.get().item().fill(filling, MoltenMetal.STEEL, 45);
		swap(scene, depot, filling);
		scene.idle(6);
		ItemStack full = mold.copy();
		ModBlocks.SAND_INGOT_MOLD.get().item().fill(full, MoltenMetal.STEEL, MoltenMetal.INGOT);
		swap(scene, depot, full);
		scene.world().modifyBlockEntityNBT(vessel, BessemerConverterBlockEntity.class, nbt -> nbt.remove("Pouring"));
		scene.idle(70);
		swap(scene, depot, ModItems.STEEL_INGOT.asStack());

		scene.world().setKineticSpeed(shaft.add(vessel), 32);
		scene.overlay().showText(70)
			.attachKeyFrame()
			.text("Stand it back up to fill it again")
			.pointAt(util.vector().centerOf(util.grid().at(2, 2, 3)))
			.placeNearTarget();
		scene.idle(38);
		scene.world().setKineticSpeed(shaft.add(vessel), 0);
		scene.idle(40);
		scene.markAsFinished();
	}

	/** The hearth's core and the bosh's middle lit or not, so the taphole's plug and the tuyeres glow. */
	/** A stove's core as it burns ({@code lit}), or shut and cracking {@code cracked} mB a tick, its bricks at
	 * {@code bricks} °C; its plinth lit to match. */
	private static void stoveAt(CreateSceneBuilder scene, Selection core, Selection base, boolean lit, boolean shut,
		float bricks, int cracked) {
		scene.world().modifyBlockEntityNBT(core, HotBlastStoveBlockEntity.class, nbt -> {
			nbt.putBoolean("Lit", lit);
			nbt.putBoolean("Shut", shut);
			nbt.putFloat("Bricks", bricks);
			nbt.putInt("Burnt", lit ? HotBlastStoveBlockEntity.BURN_RATE : 0);
			nbt.putInt("Blown", 0);
			nbt.putInt("Cracked", cracked);
		});
		scene.world().modifyBlocks(base, s -> s.setValue(HotBlastStoveBlock.LIT, lit), false);
	}

	private static void setTank(CreateSceneBuilder scene, SceneBuildingUtil util, BlockPos tank, FluidStack fluid) {
		scene.world().modifyBlockEntityNBT(util.select().position(tank), FluidTankBlockEntity.class,
			nbt -> nbt.put("TankContent", fluid.writeToNBT(new CompoundTag())));
	}

	private static void lit(CreateSceneBuilder scene, BlockPos core, BlockPos boshMiddle, boolean lit) {
		scene.world().modifyBlock(core, s -> s.setValue(BlastFurnaceSectionBlock.LIT, lit), false);
		scene.world().modifyBlock(boshMiddle, s -> s.setValue(BlastFurnaceSectionBlock.LIT, lit), false);
	}

	/** Pig iron running from the taphole onto the depot under the runner, or not. */
	private static void tap(CreateSceneBuilder scene, Selection core, boolean tapping) {
		scene.world().modifyBlockEntityNBT(core, BlastFurnaceBlockEntity.class, nbt -> {
			if (tapping) {
				nbt.put("Tapping", MoltenMetal.PIG_IRON.stack(1).writeToNBT(new CompoundTag()));
				nbt.putFloat("StreamBottom", DEPOT_TOP);
			} else
				nbt.remove("Tapping");
		});
	}

	/** What the converter holds, and what it is blowing through it. */
	private static void metal(CreateSceneBuilder scene, Selection vessel, int pig, int steel,
		BessemerConverterBlockEntity.Blast blast) {
		scene.world().modifyBlockEntityNBT(vessel, BessemerConverterBlockEntity.class, nbt -> {
			nbt.putInt("Pig", pig);
			nbt.putInt("Steel", steel);
			nbt.putInt("Blast", blast.ordinal());
			nbt.putFloat("BlastRate", blast == BessemerConverterBlockEntity.Blast.NONE ? 0
				: BessemerConverterBlockEntity.BLOW_RATE);
		});
	}

	private static void swap(CreateSceneBuilder scene, BlockPos depot, ItemStack stack) {
		scene.world().removeItemsFromBelt(depot);
		scene.world().createItemOnBeltLike(depot, Direction.UP, stack);
	}
}
