package com.mcremix.ponder;

import java.util.List;

import com.mcremix.energistics.Energistics;
import com.mcremix.fluids.Chemical;
import com.mcremix.heat.HeatLevel;
import com.mcremix.kiln.SteelFurnaceFuels;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.kinetics.mixer.MechanicalMixerBlockEntity;
import com.simibubi.create.content.processing.basin.BasinBlockEntity;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;

import org.patryk3211.powergrid.ponder.base.PowerGridSceneBuilder;

import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.element.ElementLink;
import net.createmod.ponder.api.element.EntityElement;
import net.createmod.ponder.api.element.WorldSectionElement;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Ponder scenes for what comes before a network of Applied Energistics' (0.165.0): the meteorite its crystals and presses are
 * found in, growing more of the crystals at home, charging them and making fluix, and stamping out processors. The builds
 * are tools/gen_energistics_ponder.py's.
 */
public class EnergisticsScenes {
	/** The near half of the rock is lifted off, and what was inside it taken. */
	public static void meteorite(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("sky_stone_meteorite", "Inside a meteorite");
		scene.configureBasePlate(0, 0, 7);
		scene.scaleSceneView(0.8f);
		Scenery.showPlate(scene, util, "energistics/meteorite");
		scene.idle(5);

		BlockPos cube = util.grid().at(3, 1, 3), cluster = util.grid().at(3, 2, 4);
		Selection near = util.select().fromTo(1, 1, 0, 5, 5, 2), rest = util.select().fromTo(1, 1, 3, 5, 5, 6);
		scene.world().showSection(rest, Direction.DOWN);
		ElementLink<WorldSectionElement> lid =
			scene.world().showIndependentSection(near, Direction.DOWN);
		scene.idle(20);
		scene.overlay().showText(100)
			.attachKeyFrame()
			.text("Some of the moon's big craters hold a boulder of black sky stone, split in two where it hit. It takes an iron pickaxe to cut")
			.pointAt(util.vector().of(1.5, 2.5, 1))
			.placeNearTarget();
		scene.idle(110);

		scene.world().hideIndependentSection(lid, Direction.UP);
		scene.idle(20);
		scene.overlay().showText(90)
			.attachKeyFrame()
			.text("It was hollow, and certus quartz grew inside. Its crystals are what Applied Energistics is built on")
			.pointAt(util.vector().centerOf(cluster))
			.placeNearTarget();
		scene.idle(100);

		scene.world().destroyBlock(cluster);
		ElementLink<EntityElement> crystals = scene.world().createItemEntity(util.vector().centerOf(cluster),
			util.vector().of(0, 0.1, -0.1), stack("certus_quartz_crystal", 4));
		scene.idle(15);
		scene.overlay().showText(100)
			.attachKeyFrame()
			.text("They grow on budding quartz, and grow back if you leave it be. Dug up without Silk Touch, it comes away a grade poorer")
			.pointAt(util.vector().blockSurface(cluster.south(), Direction.NORTH))
			.placeNearTarget();
		scene.idle(110);
		scene.world().modifyEntity(crystals, Entity::discard);

		scene.world().destroyBlock(cube);
		String[] presses = { "logic_processor_press", "calculation_processor_press", "engineering_processor_press",
			"silicon_press" };
		for (int i = 0; i < presses.length; i++)
			scene.world().createItemEntity(util.vector().centerOf(cube), util.vector().of(0.08 * (i - 1.5), 0.16, -0.06),
				stack(presses[i], 1));
		scene.idle(15);
		scene.overlay().showText(100)
			.attachKeyFrame()
			.colored(PonderPalette.GREEN)
			.text("The Mysterious Cube held four presses. Every processor you'll ever make starts with one, so don't leave them behind")
			.pointAt(util.vector().centerOf(cube))
			.placeNearTarget();
		scene.idle(110);

		scene.overlay().showControls(util.vector().of(1.5, 1.5, 3), Pointing.DOWN, 90).withItem(stack("meteorite_compass", 1));
		scene.overlay().showText(90)
			.attachKeyFrame()
			.text("A Meteorite Compass points to the nearest one, as long as somebody has been near it before")
			.pointAt(util.vector().of(1.5, 1.4, 3))
			.placeNearTarget();
		scene.idle(100);
		scene.markAsFinished();
	}

	/** Water glass run over seeds in a Steel Furnace. Only the server fires, so the scene sets the furnace's state. */
	public static void growing(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("growing_certus", "Growing certus quartz at home");
		scene.configureBasePlate(0, 0, 5);
		Scenery.showPlate(scene, util, "energistics/growing");
		scene.idle(5);

		BlockPos furnace = util.grid().at(2, 2, 2), tank = util.grid().at(2, 2, 0);
		Selection supply = util.select().fromTo(1, 1, 0, 2, 2, 1), fuel = util.select().fromTo(2, 1, 2, 4, 1, 3);
		Selection pump = util.select().position(2, 2, 1), cog = util.select().fromTo(1, 2, 0, 1, 2, 1);
		Selection fuelPump = util.select().position(3, 1, 2), fuelCog = util.select().fromTo(3, 1, 3, 4, 1, 3);
		Vec3 chamber = util.vector().blockSurface(furnace, Direction.WEST).add(0, 0.2, 0);
		SteelFurnaceFuels.Fuel gas = SteelFurnaceFuels.of(Chemical.FUEL_GAS.stack(1));
		ItemStack seeds = stack("certus_quartz_crystal", 4);
		ItemStack[] none = { ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY };
		ItemStack[] chambered = { seeds, ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY };

		scene.world().showSection(supply, Direction.DOWN);
		scene.idle(15);
		scene.overlay().showText(110)
			.attachKeyFrame()
			.text("This tank holds water glass: Nether Quartz dissolved in hot caustic soda, in a heated basin. Given a chance, it comes back out")
			.pointAt(util.vector().blockSurface(tank, Direction.WEST))
			.placeNearTarget();
		scene.idle(120);

		scene.world().showSection(fuel, Direction.DOWN);
		scene.idle(5);
		scene.world().showSection(util.select().position(furnace), Direction.DOWN);
		HeatScenes.setKiln(scene, util, furnace, none, ItemStack.EMPTY, ItemStack.EMPTY, HeatLevel.COLD, false);
		scene.idle(15);
		scene.world().setKineticSpeed(fuelCog, 16);
		scene.world().setKineticSpeed(fuelPump, -16);
		SteelFurnaceScenes.setSteelFurnace(scene, util, furnace, true, HeatLevel.HOT, gas, 4, null);
		scene.idle(10);
		scene.overlay().showControls(chamber, Pointing.RIGHT, 40).rightClick().withItem(seeds);
		scene.idle(10);
		HeatScenes.setKiln(scene, util, furnace, chambered, ItemStack.EMPTY, ItemStack.EMPTY, HeatLevel.HOT, false);
		SteelFurnaceScenes.setSteelFurnace(scene, util, furnace, true, HeatLevel.HOT, gas, 4, null);
		scene.overlay().showText(90)
			.attachKeyFrame()
			.text("Give it something to grow on: a few Certus Quartz Crystals in a Steel Furnace, for seeds")
			.pointAt(chamber)
			.placeNearTarget();
		scene.idle(100);

		scene.world().setKineticSpeed(cog, 16);
		scene.world().setKineticSpeed(pump, -16);
		scene.idle(10);
		scene.overlay().showText(110)
			.attachKeyFrame()
			.colored(PonderPalette.GREEN)
			.text("Run water glass over them at Hot or more. Every 250 mB grows two crystals in half a minute, and gives back most of its caustic soda")
			.pointAt(chamber)
			.placeNearTarget();
		for (int i = 0; i < 4; i++) {
			scene.idle(25);
			scene.world().createItemEntity(chamber.add(-0.2, -0.2, 0), util.vector().of(-0.08, 0.1, 0.03 * (i - 1.5)),
				stack("certus_quartz_crystal", 2));
		}
		scene.idle(20);
		scene.overlay().showText(80)
			.attachKeyFrame()
			.text("A seed cracks after eight batches, so hold back a few of what you grow")
			.pointAt(chamber)
			.placeNearTarget();
		scene.idle(90);
		scene.markAsFinished();
	}

	public static void charger(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("charging_certus", "Charging quartz and making fluix");
		scene.configureBasePlate(0, 0, 5);
		Scenery.showPlate(scene, util, "energistics/charger");
		scene.idle(5);

		BlockPos charger = util.grid().at(3, 1, 1), crank = charger.above();
		BlockPos basin = util.grid().at(1, 1, 3), mixer = basin.above(2);
		Selection drive = util.select().fromTo(1, 1, 4, 1, 3, 4);
		Vec3 slot = util.vector().blockSurface(charger, Direction.WEST);
		scene.world().showSection(util.select().fromTo(charger, crank), Direction.DOWN);
		scene.idle(15);
		scene.overlay().showControls(slot, Pointing.RIGHT, 40).rightClick().withItem(stack("certus_quartz_crystal", 1));
		scene.idle(10);
		holds(scene, util, charger, stack("certus_quartz_crystal", 1));
		scene.overlay().showText(100)
			.attachKeyFrame()
			.text("A Charger fills a Certus Quartz Crystal with electricity. It runs on a network's power, or on a Wooden Crank and some patience")
			.pointAt(slot)
			.placeNearTarget();
		scene.idle(30);
		turn(scene, crank, 90);
		scene.idle(80);
		holds(scene, util, charger, stack("charged_certus_quartz_crystal", 1));
		scene.effects().emitParticles(util.vector().centerOf(charger), scene.effects()
			.particleEmitterWithinBlockSpace(ParticleTypes.ELECTRIC_SPARK, util.vector().of(0, 0.05, 0)), 6, 10);
		scene.idle(20);

		ItemStack[] parts = { stack("charged_certus_quartz_crystal", 1), new ItemStack(Items.REDSTONE), new ItemStack(Items.QUARTZ) };
		basin(scene, util, basin, 250, List.of(), ItemStack.EMPTY);
		scene.world().showSection(util.select().fromTo(basin, mixer).add(drive), Direction.DOWN);
		scene.idle(15);
		scene.world().setKineticSpeed(drive, 32);
		scene.world().setKineticSpeed(util.select().position(mixer), -32);
		for (int i = 0; i < parts.length; i++) {
			scene.overlay().showControls(util.vector().topOf(basin), Pointing.RIGHT, 25).withItem(parts[i]);
			scene.idle(10);
			basin(scene, util, basin, 250, List.of(parts).subList(0, i + 1), ItemStack.EMPTY);
			scene.idle(20);
		}
		scene.world().modifyBlockEntity(mixer, MechanicalMixerBlockEntity.class,
			MechanicalMixerBlockEntity::startProcessingBasin);
		scene.overlay().showText(100)
			.attachKeyFrame()
			.text("Mix it with Redstone, Nether Quartz and a little water, and the three grow together into two Fluix Crystals")
			.pointAt(util.vector().blockSurface(basin, Direction.WEST))
			.placeNearTarget();
		scene.idle(110);
		basin(scene, util, basin, 0, List.of(), stack("fluix_crystal", 2));
		scene.overlay().showControls(util.vector().topOf(basin), Pointing.RIGHT, 70).withItem(stack("fluix_crystal", 2));
		scene.overlay().showText(80)
			.attachKeyFrame()
			.colored(PonderPalette.GREEN)
			.text("Fluix carries a network's signals, so it goes into every cable. Make plenty")
			.pointAt(util.vector().blockSurface(basin, Direction.WEST))
			.placeNearTarget();
		scene.idle(90);
		scene.markAsFinished();
	}

	/** What lies in a basin: water, what's to be mixed and what came of it. */
	private static void basin(CreateSceneBuilder scene, SceneBuildingUtil util, BlockPos basin, int water, List<ItemStack> in,
		ItemStack out) {
		scene.world().modifyBlockEntityNBT(util.select().position(basin), BasinBlockEntity.class, nbt -> {
			ItemStackHandler items = new ItemStackHandler(9), made = new ItemStackHandler(9);
			for (int i = 0; i < in.size(); i++)
				items.setStackInSlot(i, in.get(i).copy());
			made.setStackInSlot(0, out.copy());
			nbt.put("InputItems", items.serializeNBT());
			nbt.put("OutputItems", made.serializeNBT());
		});
		ElectrolysisScenes.setBasin(scene, basin, water == 0 ? FluidStack.EMPTY : new FluidStack(Fluids.WATER, water), FluidStack.EMPTY);
	}

	public static void inscriber(SceneBuilder builder, SceneBuildingUtil util) {
		PowerGridSceneBuilder scene = new PowerGridSceneBuilder(builder);
		scene.title("inscriber", "Stamping out processors");
		scene.configureBasePlate(0, 0, 5);
		Scenery.showPlate(scene, util, "energistics/inscriber");
		scene.idle(5);

		BlockPos low = util.grid().at(2, 1, 2), middle = low.above(), high = middle.above();
		BlockPos acceptor = util.grid().at(3, 1, 2), connector = util.grid().at(3, 1, 1), battery = util.grid().at(4, 1, 0);
		Vec3 front = util.vector().blockSurface(low, Direction.WEST);
		ItemStack sheet = AllItems.GOLDEN_SHEET.asStack(), die = item("esoterra_core:etched_die");
		ItemStack solder = item("esoterra_core:solder_wire");
		ItemStack logicPress = stack("logic_processor_press", 1), siliconPress = stack("silicon_press", 1);
		ItemStack logic = stack("printed_logic_processor", 1), silicon = stack("printed_silicon", 1);
		ItemStack processor = stack("logic_processor", 1);

		scene.world().showSection(util.select().position(low), Direction.DOWN);
		scene.idle(15);
		load(scene, util, low, logicPress, ItemStack.EMPTY, sheet);
		scene.overlay().showText(100)
			.attachKeyFrame()
			.text("An Inscriber is a stamp. A press goes in the top and what it marks in the middle: here, a Golden Sheet for a logic circuit")
			.pointAt(front)
			.placeNearTarget();
		stamp(scene, util, low, logic);
		load(scene, util, low, siliconPress, ItemStack.EMPTY, die);
		scene.overlay().showText(100)
			.attachKeyFrame()
			.text("The Inscriber Silicon Press sets an Etched Die in its frame the same way")
			.pointAt(front)
			.placeNearTarget();
		stamp(scene, util, low, silicon);
		load(scene, util, low, logic, silicon, solder);
		scene.overlay().showText(100)
			.attachKeyFrame()
			.colored(PonderPalette.GREEN)
			.text("The two halves need no press: circuit on top, silicon underneath and Solder Wire between them. That's a Logic Processor")
			.pointAt(front)
			.placeNearTarget();
		stamp(scene, util, low, processor);

		holds(scene, util, low, siliconPress, ItemStack.EMPTY, die);
		scene.world().showSection(util.select().position(middle), Direction.DOWN);
		scene.idle(5);
		holds(scene, util, high, logicPress, ItemStack.EMPTY, sheet);
		scene.world().showSection(util.select().position(high), Direction.DOWN);
		scene.idle(15);
		press(scene, util, low);
		press(scene, util, high);
		scene.idle(16);
		holds(scene, util, middle, logic, silicon, solder);
		holds(scene, util, low, siliconPress);
		holds(scene, util, high, logicPress);
		scene.idle(5);
		press(scene, util, middle);
		scene.idle(16);
		holds(scene, util, middle, ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY, processor);
		scene.overlay().showText(100)
			.attachKeyFrame()
			.text("Stacked three high and set to export by themselves, the outer two hand their halves to the one in the middle")
			.pointAt(util.vector().blockSurface(middle, Direction.WEST))
			.placeNearTarget();
		scene.idle(110);

		scene.world().showSection(util.select().position(acceptor), Direction.WEST);
		scene.idle(5);
		scene.world().showSection(util.select().position(connector), Direction.SOUTH);
		scene.world().showSection(util.select().position(battery), Direction.DOWN);
		scene.idle(10);
		scene.electric().connect(battery, 0, connector, 0, DyeColor.RED);
		scene.idle(5);
		scene.electric().connect(battery, 1, connector, 1, DyeColor.BLACK);
		scene.idle(10);
		scene.overlay().showText(90)
			.attachKeyFrame()
			.text("Power passes from each to the next, so one Energy Acceptor runs the stack. A Wooden Crank will do for one")
			.pointAt(util.vector().topOf(acceptor))
			.placeNearTarget();
		scene.idle(100);
		scene.markAsFinished();
	}

	// ---- that mod's machines

	static ItemStack stack(String name, int count) {
		ItemStack stack = item(Energistics.id(name).toString());
		stack.setCount(count);
		return stack;
	}

	/** An item by its id. */
	static ItemStack item(String id) {
		return new ItemStack(ForgeRegistries.ITEMS.getValue(new ResourceLocation(id)));
	}

	/** What a machine of that mod's holds, slot by slot: an Inscriber's are its top, bottom and middle, and what it made. */
	static void holds(CreateSceneBuilder scene, SceneBuildingUtil util, BlockPos pos, ItemStack... slots) {
		scene.world().modifyBlockEntityNBT(util.select().position(pos), BlockEntity.class, nbt -> {
			CompoundTag inv = new CompoundTag();
			for (int i = 0; i < slots.length; i++)
				inv.put("item" + i, slots[i].isEmpty() ? new CompoundTag() : slots[i].save(new CompoundTag()));
			nbt.put("inv", inv);
		});
	}

	/** Brings an Inscriber's stamp down once: it takes 16 ticks, there and back. */
	private static void press(CreateSceneBuilder scene, SceneBuildingUtil util, BlockPos inscriber) {
		NetworkScenes.look(scene, util.select().position(inscriber), visual -> visual.putBoolean("smash", true));
	}

	/** Puts these in an Inscriber's top, bottom and middle, each shown going in where it goes. */
	private static void load(CreateSceneBuilder scene, SceneBuildingUtil util, BlockPos inscriber, ItemStack top,
		ItemStack bottom, ItemStack middle) {
		holds(scene, util, inscriber, top, bottom, middle);
		Vec3 side = util.vector().blockSurface(inscriber, Direction.NORTH);
		scene.overlay().showControls(util.vector().topOf(inscriber), Pointing.DOWN, 60).withItem(top);
		scene.overlay().showControls(side, Pointing.RIGHT, 60).withItem(middle);
		if (!bottom.isEmpty())
			scene.overlay().showControls(side.add(-0.5, -0.5, 0), Pointing.UP, 60).withItem(bottom);
	}

	/**
	 * Stamps what an Inscriber was loaded with and shows what it made, as the words are read. A press would stay in, but that
	 * mod draws what was made only once nothing else is.
	 */
	private static void stamp(CreateSceneBuilder scene, SceneBuildingUtil util, BlockPos inscriber, ItemStack made) {
		scene.idle(60);
		press(scene, util, inscriber);
		scene.idle(12);
		holds(scene, util, inscriber, ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY, made);
		scene.overlay().showControls(util.vector().blockSurface(inscriber, Direction.NORTH), Pointing.RIGHT, 30).withItem(made);
		scene.idle(38);
	}

	/** Turns a Wooden Crank for this many ticks, 18 to a turn: its server tells it how far it has to go. */
	private static void turn(CreateSceneBuilder scene, BlockPos crank, int ticks) {
		NetworkScenes.tell(scene, crank, (byte) 0, (byte) 0, (byte) 0, (byte) ticks);
	}
}
