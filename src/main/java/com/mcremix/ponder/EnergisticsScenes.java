package com.mcremix.ponder;

import java.util.List;

import com.mcremix.McRemix;
import com.mcremix.energistics.Energistics;
import com.mcremix.fluids.Chemical;
import com.mcremix.heat.HeatLevel;
import com.mcremix.kiln.SteelFurnaceFuels;
import com.mcremix.registry.ModPowerGrid;
import com.mcremix.registry.ModSilicon;
import com.mcremix.silicon.CrystalPullerBlock;
import com.mcremix.silicon.CrystalPullerBlockEntity;
import com.simibubi.create.content.kinetics.deployer.DeployerBlockEntity;
import com.simibubi.create.content.kinetics.mixer.MechanicalMixerBlockEntity;
import com.simibubi.create.content.kinetics.press.MechanicalPressBlockEntity;
import com.simibubi.create.content.kinetics.press.PressingBehaviour;
import com.simibubi.create.content.processing.basin.BasinBlockEntity;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;

import org.patryk3211.powergrid.ponder.base.PowerGridSceneBuilder;

import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.element.ElementLink;
import net.createmod.ponder.api.element.EntityElement;
import net.createmod.ponder.api.element.TextElementBuilder;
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
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Ponder scenes for what comes before a network of Applied Energistics' (0.165.0): the meteorite its crystals and
 * photomasks are found in, growing more of the crystals at home, charging them and making fluix, and the three
 * semiconductors its processors are printed on (0.166.0). The builds are tools/gen_energistics_ponder.py's.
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
		String[] kinds = { "logic", "calculation", "engineering" };
		for (int i = 0; i < kinds.length; i++)
			scene.world().createItemEntity(util.vector().centerOf(cube), util.vector().of(0.1 * (i - 1), 0.16, -0.06),
				item("esoterra_core:" + kinds[i] + "_photomask"));
		scene.idle(15);
		scene.overlay().showText(100)
			.attachKeyFrame()
			.colored(PonderPalette.GREEN)
			.text("The Mysterious Cube held three photomasks, one for each kind of processor. They never wear out and are easy to copy, so one cube will do")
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

	/** Buds filling out on a budding block, all of them a step at a time, and then the same hurried along. */
	public static void budding(SceneBuilder builder, SceneBuildingUtil util) {
		PowerGridSceneBuilder scene = new PowerGridSceneBuilder(builder);
		scene.title("budding_quartz", "Quartz that grows by itself");
		scene.configureBasePlate(0, 0, 5);
		Scenery.showPlate(scene, util, "energistics/budding");
		scene.idle(5);

		BlockPos quartz = util.grid().at(2, 1, 2), acceptor = util.grid().at(3, 1, 3), battery = util.grid().at(4, 1, 4);
		BlockPos front = quartz.north();
		Selection buds = util.select().position(quartz.above()).add(util.select().position(front))
			.add(util.select().position(quartz.west()));
		Selection accelerators = util.select().position(3, 1, 2).add(util.select().position(2, 1, 3));
		Vec3 face = util.vector().blockSurface(quartz, Direction.NORTH);
		scene.world().showSection(util.select().position(quartz), Direction.DOWN);
		scene.idle(10);
		scene.world().showSection(buds, Direction.DOWN);
		scene.idle(10);
		NetworkScenes.say(scene, 100)
			.text("Budding quartz grows a bud on every side you leave open, and each fills out in four steps into a cluster")
			.pointAt(face);
		for (String size : new String[] { "medium_quartz_bud", "large_quartz_bud", "quartz_cluster" }) {
			scene.idle(28);
			grow(scene, buds, size);
		}
		scene.idle(26);
		scene.world().destroyBlock(front);
		ElementLink<EntityElement> crystals = scene.world().createItemEntity(util.vector().centerOf(front),
			util.vector().of(0, 0.1, -0.06), stack("certus_quartz_crystal", 4));
		scene.idle(10);
		NetworkScenes.say(scene, 90)
			.text("A cluster breaks into four crystals, and a bud only into dust. So let them finish")
			.pointAt(util.vector().centerOf(front));
		scene.idle(100);
		scene.world().modifyEntity(crystals, Entity::discard);

		scene.world().setBlock(quartz, Energistics.block("chipped_budding_quartz").defaultBlockState(), true);
		scene.idle(5);
		scene.overlay().showControls(util.vector().topOf(quartz.above()), Pointing.DOWN, 95)
			.withItem(stack("charged_certus_quartz_crystal", 1));
		NetworkScenes.say(scene, 100)
			.text("The block cracks a grade at a time as they grow. Thrown in water with a Charged Certus Quartz Crystal, it gets one back")
			.pointAt(face);
		scene.idle(110);
		scene.world().setBlock(quartz, Energistics.block("flawless_budding_quartz").defaultBlockState(), true);
		scene.idle(5);
		NetworkScenes.say(scene, 80)
			.text("Flawless budding quartz never cracks. No tool lifts it whole, so farm it where you find it, or move it with a Spatial IO Port")
			.pointAt(face);
		scene.idle(90);

		scene.world().showSection(accelerators, Direction.DOWN);
		scene.idle(5);
		scene.world().showSection(util.select().position(acceptor).add(util.select().position(battery)), Direction.DOWN);
		scene.idle(10);
		wire(scene, battery, acceptor);
		scene.idle(5);
		scene.world().modifyBlocks(accelerators, state -> NetworkScenes.set(state, "powered", "true"), false);
		grow(scene, util.select().position(front), "small_quartz_bud");
		NetworkScenes.say(scene, 110)
			.colored(PonderPalette.GREEN)
			.text("A Growth Accelerator hurries whatever it touches: quartz, crops and saplings alike. Power gets in only at its two ends")
			.pointAt(util.vector().blockSurface(util.grid().at(3, 1, 2), Direction.NORTH));
		for (String size : new String[] { "medium_quartz_bud", "large_quartz_bud", "quartz_cluster" }) {
			scene.idle(15);
			grow(scene, util.select().position(front), size);
		}
		scene.idle(75);
		scene.markAsFinished();
	}

	/** Turns the buds at {@code where} into ones of this size, each facing as it does. */
	private static void grow(CreateSceneBuilder scene, Selection where, String size) {
		scene.world().modifyBlocks(where, state -> {
			BlockState grown = Energistics.block(size).defaultBlockState();
			return state.hasProperty(BlockStateProperties.FACING)
				? grown.setValue(BlockStateProperties.FACING, state.getValue(BlockStateProperties.FACING))
				: grown.setValue(BlockStateProperties.FACING, Direction.NORTH);
		}, true);
	}

	/** Runs a red wire and a black one from a battery to an Energy Acceptor, and lights its window. */
	static void wire(PowerGridSceneBuilder scene, BlockPos battery, BlockPos acceptor) {
		scene.electric().connect(battery, 0, acceptor, 0, DyeColor.RED);
		scene.idle(5);
		scene.electric().connect(battery, 1, acceptor, 1, DyeColor.BLACK);
		scene.idle(5);
		NetworkScenes.lit(scene, acceptor, true);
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
		Vec3 slot = util.vector().blockSurface(charger, Direction.WEST), edge = util.vector().of(4, 1.5, 1);
		scene.world().showSection(util.select().fromTo(charger, crank), Direction.DOWN);
		scene.idle(15);
		scene.overlay().showControls(edge, Pointing.RIGHT, 40).rightClick().withItem(stack("certus_quartz_crystal", 1));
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
		scene.overlay().showControls(edge, Pointing.RIGHT, 70).withItem(stack("wireless_crafting_terminal", 1));
		NetworkScenes.say(scene, 80)
			.text("Wireless terminals, the Matter Cannon and the other powered tools fill up in one too")
			.pointAt(slot);
		scene.idle(90);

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

	/**
	 * Gallium arsenide pulled on the left and silicon carbide on the right. As in the puller's own scene
	 * ({@link SiliconScenes}), the scene sets what the server would.
	 */
	public static void crystals(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("three_crystals", "A crystal for each processor");
		scene.configureBasePlate(0, 0, 6);
		scene.scaleSceneView(0.8f);
		scene.setSceneOffsetY(-1);
		Scenery.showPlate(scene, util, "energistics/crystals");
		scene.idle(5);

		BlockPos left = util.grid().at(4, 2, 2), right = util.grid().at(1, 2, 2);
		scene.world().showSection(util.select().fromTo(4, 1, 2, 4, 4, 2), Direction.DOWN);
		scene.idle(5);
		scene.world().showSection(util.select().fromTo(2, 1, 2, 3, 2, 2), Direction.DOWN);
		scene.idle(5);
		scene.world().showSection(util.select().fromTo(1, 1, 2, 1, 4, 2), Direction.DOWN);
		scene.idle(15);
		scene.overlay().showControls(util.vector().blockSurface(left.above(), Direction.NORTH), Pointing.RIGHT, 100)
			.withItem(ModSilicon.ETCHED_WAFER.asStack());
		NetworkScenes.say(scene, 110)
			.text("Each processor is cut from a crystal of its own. For logic that's silicon: an Etched Wafer, wired up in aluminium")
			.pointAt(util.vector().blockSurface(left.above(), Direction.WEST));
		scene.idle(120);

		charge(scene, util, left, item("esoterra_core:gallium_ingot"), item("esoterra_core:arsenic"),
			ModSilicon.BORON_OXIDE.asStack(), ModSilicon.QUARTZ_CRUCIBLE.asStack());
		pull(scene, util, left, "gallium_arsenide_boule", NetworkScenes.say(scene, 120)
			.text("For calculation it's gallium arsenide, which electrons cross six times as fast. Boron Oxide melts into a lid that keeps the arsenic in"));

		scene.world().modifyBlock(right.below(), state -> state.setValue(BlazeBurnerBlock.HEAT_LEVEL,
			BlazeBurnerBlock.HeatLevel.SEETHING), false);
		charge(scene, util, right, new ItemStack(ModPowerGrid.POLYSILICON.get(), 2), item("esoterra_core:chromium_button"),
			item("esoterra_core:carbon_crucible"));
		pull(scene, util, right, "silicon_carbide_boule", NetworkScenes.say(scene, 120)
			.text("For engineering it's silicon carbide, grown at Blazing heat. Its carbon comes out of the crucible, which is used up"));

		for (String crystal : new String[] { "gallium_arsenide", "silicon_carbide" })
			scene.overlay().showControls(util.vector().blockSurface((crystal.startsWith("g") ? left : right).above(),
				Direction.NORTH), Pointing.RIGHT, 100).withItem(item("esoterra_core:sawn_" + crystal + "_wafer"));
		NetworkScenes.say(scene, 100)
			.colored(PonderPalette.GREEN)
			.text("Both grow under argon at 16 RPM, as silicon does. A Mechanical Saw slices each boule into sixteen wafers")
			.pointAt(util.vector().topOf(util.grid().at(2, 2, 2)));
		scene.idle(110);
		scene.markAsFinished();
	}

	/** Puts a charge in a Crystal Puller by hand, a thing at a time. */
	private static void charge(CreateSceneBuilder scene, SceneBuildingUtil util, BlockPos puller, ItemStack... parts) {
		for (ItemStack part : parts) {
			scene.overlay().showControls(util.vector().blockSurface(puller, Direction.NORTH), Pointing.RIGHT, 22).rightClick()
				.withItem(part);
			scene.idle(26);
		}
	}

	/** Melts the charge and draws the crystal, while {@code words} are read, and leaves it in the pull chamber. */
	private static void pull(CreateSceneBuilder scene, SceneBuildingUtil util, BlockPos puller, String boule,
		TextElementBuilder words) {
		words.pointAt(util.vector().blockSurface(puller.above(), Direction.WEST));
		Selection turning = util.select().fromTo(puller.above(), puller.above(2));
		scene.world().modifyBlock(puller, state -> state.setValue(CrystalPullerBlock.LIT, true), false);
		SiliconScenes.state(scene, util, puller, nbt -> {
			nbt.putString("Loaded", McRemix.asResource("crystal_pulling/" + boule).toString());
			nbt.putFloat("Melt", 0.6f);
			nbt.putFloat("Pull", 0);
			nbt.putBoolean("Hot", true);
			nbt.putByte("Status", (byte) CrystalPullerBlockEntity.Status.MELTING.ordinal());
		});
		scene.idle(20);
		scene.world().setKineticSpeed(turning, 16);
		SiliconScenes.state(scene, util, puller, nbt -> {
			nbt.putFloat("Melt", 1);
			nbt.putByte("Status", (byte) CrystalPullerBlockEntity.Status.PULLING.ordinal());
		});
		SiliconScenes.grow(scene, util, puller, 0, 1, 90);
		scene.world().setKineticSpeed(turning, 0);
		SiliconScenes.made(scene, util, puller, item("esoterra_core:" + boule));
		scene.idle(20);
	}

	/** Photomasks held over wafers by a Deployer, and dies built up into processors. */
	public static void processors(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("printing_processors", "Printing processors");
		scene.configureBasePlate(0, 0, 5);
		// smaller and lower, so the motor sits under the title
		scene.scaleSceneView(0.9f);
		scene.setSceneOffsetY(-1);
		Scenery.showPlate(scene, util, "energistics/processors");
		scene.idle(5);

		BlockPos depot = util.grid().at(3, 1, 2), deployer = util.grid().at(3, 3, 2);
		BlockPos second = util.grid().at(1, 1, 2), press = util.grid().at(1, 3, 2);
		Selection turning = util.select().fromTo(1, 3, 2, 4, 3, 2);
		Vec3 onDepot = util.vector().topOf(depot).add(0, -0.1, 0), onSecond = util.vector().topOf(second).add(0, -0.1, 0);
		ItemStack mask = item("esoterra_core:logic_photomask");
		scene.world().showSection(util.select().position(depot), Direction.DOWN);
		scene.idle(5);
		scene.world().showSection(util.select().fromTo(4, 1, 2, 4, 3, 2).add(util.select().position(deployer)), Direction.DOWN);
		scene.idle(10);
		scene.world().setKineticSpeed(turning, 32);
		held(scene, util, deployer, mask);
		scene.overlay().showControls(util.vector().blockSurface(deployer, Direction.NORTH), Pointing.RIGHT, 40).rightClick()
			.withItem(mask);
		lay(scene, depot, item("esoterra_core:incomplete_logic_wafer"));
		scene.idle(10);
		NetworkScenes.say(scene, 100)
			.text("Pour Photoresist over a wafer and have a Deployer lay a photomask on it. That prints the chips, and the mask comes back up unmarked")
			.pointAt(onDepot);
		scene.idle(35);
		deploy(scene, deployer, () -> lay(scene, depot, item("esoterra_core:logic_wafer")));
		scene.idle(25);
		lay(scene, depot, item("esoterra_core:photomask"));
		scene.idle(10);
		NetworkScenes.say(scene, 90)
			.text("Lay it on a plain Photomask and it prints a copy of itself, for a second line or a spare")
			.pointAt(onDepot);
		scene.idle(20);
		deploy(scene, deployer, () -> lay(scene, depot, mask));
		scene.idle(30);

		String[] kinds = { "logic", "calculation", "engineering" };
		ItemStack[] with = { item("esoterra_core:aluminium_nugget"), new ItemStack(Items.GOLD_NUGGET),
			item("esoterra_core:fluorine_cylinder") };
		held(scene, util, deployer, ItemStack.EMPTY);
		NetworkScenes.say(scene, 120)
			.text("The rest depends on the crystal: aluminium wires up silicon, gold and Acetone make gates on gallium arsenide, and only fluorine cuts silicon carbide")
			.pointAt(onDepot);
		for (int i = 0; i < kinds.length; i++) {
			lay(scene, depot, item("esoterra_core:incomplete_" + kinds[i] + "_wafer"));
			scene.overlay().showControls(util.vector().topOf(depot), Pointing.RIGHT, 35).withItem(with[i]);
			scene.idle(43);
		}

		lay(scene, depot, item("esoterra_core:logic_wafer"));
		scene.world().showSection(util.select().position(second), Direction.DOWN);
		scene.idle(5);
		scene.world().showSection(util.select().fromTo(1, 3, 2, 2, 3, 2), Direction.DOWN);
		scene.idle(10);
		lay(scene, second, item("esoterra_core:logic_die"));
		NetworkScenes.say(scene, 110)
			.text("A saw cuts four dies from each wafer. Give one Gold Wire for legs, a Certus Quartz Crystal to keep time and Bakelite for a case")
			.pointAt(onSecond);
		for (ItemStack part : new ItemStack[] { item("powergrid:golden_wire"), stack("certus_quartz_crystal", 1),
			item("esoterra_core:bakelite") }) {
			scene.idle(10);
			scene.overlay().showControls(util.vector().topOf(second), Pointing.RIGHT, 25).withItem(part);
			scene.idle(15);
			lay(scene, second, item("esoterra_core:incomplete_logic_processor"));
			scene.idle(12);
		}
		scene.idle(10);
		scene.world().modifyBlockEntity(press, MechanicalPressBlockEntity.class,
			be -> be.getPressingBehaviour().start(PressingBehaviour.Mode.BELT));
		scene.idle(30);
		scene.world().modifyBlockEntity(press, MechanicalPressBlockEntity.class, be -> be.getPressingBehaviour()
			.makePressingParticleEffect(onSecond, stack("logic_processor", 1)));
		lay(scene, second, stack("logic_processor", 1));
		scene.idle(5);
		NetworkScenes.say(scene, 90)
			.colored(PonderPalette.GREEN)
			.text("Press it shut and it's a processor. All three kinds take the same three parts, so one line can make them all")
			.pointAt(onSecond);
		scene.idle(100);
		scene.markAsFinished();
	}

	/** Puts this on a Depot, in place of what was there. */
	private static void lay(CreateSceneBuilder scene, BlockPos depot, ItemStack stack) {
		scene.world().removeItemsFromBelt(depot);
		scene.world().createItemOnBeltLike(depot, Direction.UP, stack);
	}

	private static void held(CreateSceneBuilder scene, SceneBuildingUtil util, BlockPos deployer, ItemStack stack) {
		scene.world().modifyBlockEntityNBT(util.select().position(deployer), DeployerBlockEntity.class,
			nbt -> nbt.put("HeldItem", stack.save(new CompoundTag())));
	}

	/** Brings a Deployer's hand down, does what it does there and takes it up again, in 50 ticks. */
	private static void deploy(CreateSceneBuilder scene, BlockPos deployer, Runnable there) {
		scene.world().moveDeployer(deployer, 1, 25);
		scene.idle(25);
		there.run();
		scene.world().moveDeployer(deployer, -1, 25);
		scene.idle(25);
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

	/** What a machine of that mod's holds, slot by slot. */
	static void holds(CreateSceneBuilder scene, SceneBuildingUtil util, BlockPos pos, ItemStack... slots) {
		scene.world().modifyBlockEntityNBT(util.select().position(pos), BlockEntity.class, nbt -> {
			CompoundTag inv = new CompoundTag();
			for (int i = 0; i < slots.length; i++)
				inv.put("item" + i, slots[i].isEmpty() ? new CompoundTag() : slots[i].save(new CompoundTag()));
			nbt.put("inv", inv);
		});
	}

	/** Turns a Wooden Crank for this many ticks, 18 to a turn: its server tells it how far it has to go. */
	private static void turn(CreateSceneBuilder scene, BlockPos crank, int ticks) {
		NetworkScenes.tell(scene, crank, (byte) 0, (byte) 0, (byte) 0, (byte) ticks);
	}
}
