package com.mcremix.ponder;

import com.mcremix.car.OffRoader;
import com.mcremix.fluids.Chemical;
import com.mcremix.heat.HeatLevel;
import com.mcremix.kiln.SteelFurnaceFuels;
import com.mcremix.kinetics.WoodSpecies;
import com.mcremix.pressurizer.PressurizerBlockEntity;
import com.mcremix.registry.ModCar;
import com.mcremix.registry.ModFluids;
import com.mcremix.registry.ModOil;
import com.mcremix.registry.ModWoodBlocks;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;

import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.element.ElementLink;
import net.createmod.ponder.api.element.EntityElement;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.fluids.FluidStack;

/**
 * Ponder scenes for the off-roader (0.48.0): building one where it stands, with chests of any wood in its trunk
 * (0.81.0), down to dyeing its awning or laying a banner over it (0.52.1), tapping jungle trees for the latex its tyres
 * are made of, and (0.71.0) making their rubber from ethanol instead. The car is an entity, so nothing simulates it
 * here: {@link OffRoader#forPonder} shows the parts fitted so far, and it is rolled forward by hand. The schematics are
 * tools/gen_car.py's and gen_rubber.py's; the camera looks from the north-west, so the car faces north with its
 * driver's side, the west, to the viewer.
 */
public class CarScenes {
	/** The car's middle, on the plate; it faces north. */
	private static final double X = 3.5, Z = 3.5;
	private static final float FACING_NORTH = 180;
	/** How far it rolls off once it's built. */
	private static final double ROLL = 1.2;

	public static void build(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("offroader", "Building an Off-Roader");
		scene.configureBasePlate(0, 0, 7);
		Scenery.showPlate(scene, util, "offroader/build");
		scene.idle(10);

		// body frame to the scene: its left is west, its front north, its middle its rest height over the plate
		Vec3 ground = util.vector().of(X, 1, Z);
		scene.overlay().showControls(ground, Pointing.DOWN, 30).rightClick().withItem(ModCar.CHASSIS.asStack());
		scene.idle(10);
		ElementLink<EntityElement> car = scene.world().createEntity(level -> {
			OffRoader c = OffRoader.place(level, X, 1, Z, FACING_NORTH);
			c.forPonder(0, 0, null);
			return c;
		});
		scene.idle(15);
		scene.overlay().showText(80)
			.attachKeyFrame()
			.text("Off-Roaders are built where they'll stand. Set the Chassis down on open ground, facing the way it should go")
			.pointAt(at(0.75, -0.05, -0.3))
			.placeNearTarget();
		scene.idle(90);

		// the wheels, front left first: left is west, front north
		ItemStack wheel = ModCar.WHEEL.asStack();
		int[] order = { 0, 2, 1, 3 };
		int parts = 0;
		for (int i = 0; i < order.length; i++) {
			int w = order[i];
			Vec3 hub = wheel(w);
			scene.overlay().showControls(hub, w % 2 == 0 ? Pointing.LEFT : Pointing.RIGHT, 15).rightClick()
				.withItem(wheel);
			scene.idle(8);
			int fitted = parts |= 1 << w;
			scene.world().modifyEntity(car, e -> ((OffRoader) e).forPonder(fitted, 0, null));
			if (i == 0) {
				scene.overlay().showText(60)
					.attachKeyFrame()
					.text("Click each Wheel on where it goes")
					.pointAt(hub)
					.placeNearTarget();
				scene.idle(40);
			} else
				scene.idle(12);
		}
		scene.idle(30);

		Vec3 engine = at(0, 0.45, OffRoader.ENGINE_Z);
		scene.overlay().showControls(engine, Pointing.DOWN, 20).rightClick().withItem(ModOil.GASOLINE_ENGINE.asStack());
		scene.idle(8);
		scene.world().modifyEntity(car, e -> ((OffRoader) e).forPonder(OffRoader.ALL_WHEELS | OffRoader.ENGINE, 0, null));
		scene.overlay().showText(60)
			.attachKeyFrame()
			.text("A Gasoline Engine drops in next, while there's no body in the way. A diesel won't fit")
			.pointAt(engine)
			.placeNearTarget();
		scene.idle(70);

		Vec3 body = at(1.2, 1.0, OffRoader.SPEC.rearAxle);
		scene.overlay().showControls(body, Pointing.LEFT, 20).rightClick().withItem(ModCar.BODY.asStack());
		scene.idle(8);
		int built = OffRoader.ALL_WHEELS | OffRoader.ENGINE | OffRoader.BODY;
		scene.world().modifyEntity(car, e -> ((OffRoader) e).forPonder(built, 0, null));
		scene.overlay().showText(50)
			.attachKeyFrame()
			.text("Then the Body")
			.pointAt(body)
			.placeNearTarget();
		scene.idle(60);

		ItemStack seat = AllBlocks.SEATS.get(DyeColor.BROWN).asStack();
		for (int s = 0; s < OffRoader.SEATS; s++) {
			Vec3 at = at(OffRoader.SEAT[s][0], OffRoader.SEAT[s][1] + 0.2, OffRoader.SEAT[s][2]);
			scene.overlay().showControls(at, Pointing.DOWN, 12).rightClick().withItem(seat);
			scene.idle(6);
			int fitted = s + 1;
			scene.world().modifyEntity(car, e -> ((OffRoader) e).forPonder(built, fitted, null));
			if (s == 0) {
				scene.overlay().showText(70)
					.attachKeyFrame()
					.text("Seats are Create's, in any colour. The front left one is the driver's")
					.pointAt(at)
					.placeNearTarget();
				scene.idle(50);
			} else
				scene.idle(10);
		}
		scene.idle(30);

		Vec3 tank = at(0.86, 0.2, 0);
		scene.overlay().showControls(tank, Pointing.LEFT, 30).rightClick()
			.withItem(ModFluids.chemical(Chemical.GASOLINE).bucket().asStack());
		scene.idle(8);
		scene.overlay().showText(60)
			.attachKeyFrame()
			.text("Pour in gasoline or naphtha by the bucket")
			.pointAt(tank)
			.placeNearTarget();
		scene.idle(70);

		// its chests (0.81.0), fitted and clicked open: turned round to see the trunk, as the awning hides it from the
		// front
		scene.rotateCameraY(180);
		scene.idle(25);
		Vec3 chest = at(OffRoader.CHEST_X, OffRoader.CHEST_Y + OffRoader.CHEST_HEIGHT, OffRoader.CHEST_Z);
		ItemStack spruce = new ItemStack(ModWoodBlocks.get(ModWoodBlocks.Kind.CHEST, WoodSpecies.SPRUCE));
		for (int n = 1; n <= OffRoader.CHESTS; n++) {
			int chests = n;
			scene.overlay().showControls(chest, Pointing.DOWN, 12).rightClick().withItem(spruce);
			scene.idle(8);
			scene.world().modifyEntity(car, e -> ((OffRoader) e).setChests(spruce.copyWithCount(chests)));
			scene.idle(12);
		}
		scene.overlay().showText(70)
			.attachKeyFrame()
			.text("Chests of any wood go in the trunk. A second of the same wood makes it a double")
			.pointAt(chest)
			.placeNearTarget();
		scene.idle(80);
		scene.overlay().showControls(chest, Pointing.DOWN, 30).rightClick();
		scene.idle(8);
		scene.world().modifyEntity(car, e -> ((OffRoader) e).showChestOpen(true));
		scene.overlay().showText(60)
			.text("Click it to open it, or sneak and click anywhere on the car")
			.pointAt(chest)
			.placeNearTarget();
		scene.idle(70);
		scene.world().modifyEntity(car, e -> ((OffRoader) e).showChestOpen(false));
		scene.idle(10);
		scene.rotateCameraY(-180);
		scene.idle(25);

		Vec3 driver = at(OffRoader.SEAT[0][0], OffRoader.SEAT[0][1] + 0.3, OffRoader.SEAT[0][2]);
		scene.overlay().showText(90)
			.attachKeyFrame()
			.colored(PonderPalette.GREEN)
			.text("Climb in and drive with the movement keys. Jump is the handbrake, and the gears change themselves")
			.pointAt(driver)
			.placeNearTarget();
		scene.idle(40);
		// it rolls off a little way, its wheels turning, and stops
		for (int t = 1; t <= 24; t++) {
			double ahead = -ROLL * (1 - Math.cos(Math.PI * t / 24)) / 2;
			scene.world().modifyEntity(car, e -> e.lerpTo(X, e.getY(), Z + ahead, 0, 0, 1, false));
			scene.idle(1);
		}
		scene.idle(40);

		// the awning's middle, where the car stopped
		Vec3 roof = at(0, 1.56, -0.73 + ROLL);
		scene.overlay().showControls(roof, Pointing.DOWN, 30).rightClick().withItem(new ItemStack(Items.GREEN_DYE));
		scene.idle(8);
		scene.world().modifyEntity(car, e -> ((OffRoader) e).forPonder(built, OffRoader.SEATS, DyeColor.GREEN));
		scene.overlay().showText(60)
			.attachKeyFrame()
			.text("Any dye paints the awning")
			.pointAt(roof)
			.placeNearTarget();
		scene.idle(70);

		ItemStack banner = banner(Items.LIGHT_BLUE_BANNER, DyeColor.WHITE, "flo", "cbo");
		scene.overlay().showControls(roof, Pointing.DOWN, 30).rightClick().withItem(banner);
		scene.idle(8);
		scene.world().modifyEntity(car, e -> ((OffRoader) e).setBanner(banner));
		scene.overlay().showText(70)
			.attachKeyFrame()
			.text("Or lay a Banner over it, patterns and all")
			.pointAt(roof)
			.placeNearTarget();
		scene.idle(80);

		Vec3 front = wheel(0).add(0, 0, -OffRoader.SPEC.wheelRadius - 0.1);
		scene.overlay().showControls(front, Pointing.LEFT, 30).rightClick().withItem(AllItems.WRENCH.asStack());
		scene.idle(8);
		scene.overlay().showText(80)
			.attachKeyFrame()
			.colored(PonderPalette.RED)
			.text("A Wrench takes off the part nearest where you click, seats and chests first, down to the Chassis")
			.pointAt(front)
			.placeNearTarget();
		scene.idle(90);
		scene.markAsFinished();
	}

	public static void treeTap(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("tree_tap", "Tapping jungle trees");
		scene.configureBasePlate(0, 0, 5);
		scene.scaleSceneView(0.75f);
		scene.setSceneOffsetY(-1);
		Scenery.showPlate(scene, util, "tree_tap/intro");
		scene.idle(10);

		BlockPos tap = util.grid().at(1, 2, 2);
		BlockPos basin = util.grid().at(1, 1, 2);
		BlockPos log = util.grid().at(2, 2, 2);
		scene.world().showSection(util.select().fromTo(2, 1, 2, 2, 5, 2), Direction.DOWN);
		scene.idle(10);
		scene.world().showSection(util.select().fromTo(1, 5, 1, 3, 6, 3).substract(util.select().position(2, 5, 2)),
			Direction.DOWN);
		scene.idle(20);

		scene.overlay().showControls(util.vector().blockSurface(log, Direction.WEST), Pointing.LEFT, 30).rightClick()
			.withItem(ModCar.TREE_TAP.asStack());
		scene.idle(8);
		scene.world().showSection(util.select().position(tap), Direction.EAST);
		scene.idle(15);
		scene.overlay().showText(80)
			.attachKeyFrame()
			.text("Jungle trees bleed latex. Fit a Tree Tap to the trunk of a living one")
			.pointAt(util.vector().blockSurface(tap, Direction.WEST))
			.placeNearTarget();
		scene.idle(90);

		scene.world().showSection(util.select().position(basin), Direction.DOWN);
		scene.idle(15);
		scene.overlay().showText(90)
			.attachKeyFrame()
			.text("It drips into what stands under it, a millibucket a second. Basins and tanks catch it")
			.pointAt(util.vector().blockSurface(basin, Direction.WEST))
			.placeNearTarget();
		// a quarter hour's drip, sped up; a low layer would hide behind the basin's near wall from up here
		for (int mb = 200; mb <= 1000; mb += 200) {
			ElectrolysisScenes.setBasin(scene, basin, Chemical.LATEX.stack(mb), FluidStack.EMPTY);
			scene.idle(20);
		}
		scene.idle(10);

		scene.overlay().showText(90)
			.attachKeyFrame()
			.colored(PonderPalette.RED)
			.text("Only living trees bleed: a trunk topped with leaves that grew there. Logs and leaves you've placed won't do")
			.pointAt(util.vector().blockSurface(util.grid().at(2, 5, 2), Direction.WEST))
			.placeNearTarget();
		scene.idle(100);

		scene.overlay().showText(80)
			.attachKeyFrame()
			.colored(PonderPalette.GREEN)
			.text("It's slow, so tap plenty of trees. Vinegar sets latex into Raw Rubber, and sulfur and heat cure that")
			.pointAt(util.vector().topOf(basin))
			.placeNearTarget();
		scene.idle(90);
		scene.markAsFinished();
	}

	/**
	 * Synthetic rubber (0.71.0): ethanol over the zinc catalyst in a Hot Steel Furnace (cracking naphtha gives off a
	 * little butadiene too), its butadiene piped up and over into a Pressurizer with a touch of molten sodium piped in
	 * beside it, and the polybutadiene that comes of it cured as raw rubber is: rubber/synthetic. Only the server works
	 * either machine, so the scene sets what each is doing.
	 */
	public static void synthetic(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("synthetic_rubber", "Making rubber from ethanol");
		scene.configureBasePlate(0, 0, 5);
		scene.scaleSceneView(0.85f);
		scene.setSceneOffsetY(-0.25f);
		Scenery.showPlate(scene, util, "rubber/synthetic");
		scene.idle(10);

		BlockPos furnace = util.grid().at(1, 1, 2);
		BlockPos pressurizer = util.grid().at(3, 1, 2);
		BlockPos vessel = pressurizer.above();
		Vec3 chamber = util.vector().blockSurface(furnace, Direction.NORTH).add(0, 0.2, 0);
		Vec3 side = util.vector().blockSurface(vessel, Direction.NORTH);

		scene.world().showSection(util.select().position(furnace), Direction.DOWN);
		scene.idle(10);
		scene.world().showSection(util.select().fromTo(0, 1, 2, 0, 1, 3), Direction.EAST);
		scene.idle(15);
		scene.overlay().showControls(chamber, Pointing.DOWN, 40).rightClick().withItem(ModCar.ZINC_CATALYST.asStack());
		scene.idle(10);
		HeatScenes.setKiln(scene, util, furnace, new ItemStack[] { ModCar.ZINC_CATALYST.asStack(4), ItemStack.EMPTY,
			ItemStack.EMPTY, ItemStack.EMPTY }, ItemStack.EMPTY, ItemStack.EMPTY, HeatLevel.HOT, false);
		SteelFurnaceScenes.setSteelFurnace(scene, util, furnace, true, HeatLevel.HOT,
			SteelFurnaceFuels.of(Chemical.ETHANOL.stack(1)), 1, null);
		scene.overlay().showText(120)
			.attachKeyFrame()
			.text("With a Zinc Catalyst in its chamber, a Hot Steel Furnace turns ethanol into butadiene and hydrogen. Over alumina it'd be ethylene: the catalyst picks the job")
			.pointAt(chamber)
			.placeNearTarget();
		scene.idle(130);
		scene.overlay().showText(70)
			.text("Cracking naphtha gives off a little butadiene too, into the furnace's byproduct tank")
			.pointAt(util.vector().topOf(furnace))
			.placeNearTarget();
		scene.idle(80);

		scene.world().showSection(util.select().fromTo(1, 2, 2, 2, 2, 2), Direction.DOWN);
		scene.idle(10);
		scene.world().showSection(util.select().fromTo(3, 1, 2, 3, 2, 2), Direction.DOWN);
		scene.idle(10);
		scene.world().showSection(util.select().position(2, 1, 2), Direction.SOUTH);
		scene.idle(10);
		scene.world().setKineticSpeed(util.select().fromTo(2, 1, 2, 3, 1, 2), 256);
		scene.overlay().showText(100)
			.attachKeyFrame()
			.text("Pipe the butadiene into a Pressurizer turning 256 RPM or faster. It needs no heat")
			.pointAt(util.vector().blockSurface(vessel, Direction.WEST))
			.placeNearTarget();
		scene.idle(110);

		scene.world().showSection(util.select().fromTo(4, 1, 2, 4, 2, 2), Direction.DOWN);
		scene.idle(15);
		scene.world().modifyBlockEntityNBT(util.select().position(pressurizer), PressurizerBlockEntity.class,
			nbt -> nbt.putString("Job", PressurizerBlockEntity.Job.WORKING.name()));
		scene.overlay().showControls(side, Pointing.LEFT, 50).withItem(ModCar.POLYBUTADIENE.asStack());
		scene.overlay().showText(110)
			.attachKeyFrame()
			.text("A touch of molten sodium piped in beside it sets the butadiene into Polybutadiene: Buna, from BUtadiene and NAtrium")
			.pointAt(util.vector().blockSurface(util.grid().at(4, 2, 2), Direction.NORTH));
		scene.idle(120);

		scene.overlay().showText(100)
			.colored(PonderPalette.GREEN)
			.text("Cure it hot with sulfur, as you would Raw Rubber. Out comes the same Rubber, for the same tyres")
			.pointAt(side)
			.placeNearTarget();
		scene.idle(110);

		scene.overlay().showText(100)
			.attachKeyFrame()
			.colored(PonderPalette.RED)
			.text("Butadiene is heavier than air: let loose, it pools low and flashes at a flame")
			.pointAt(util.vector().topOf(util.grid().at(2, 2, 2)))
			.placeNearTarget();
		scene.idle(110);
		scene.markAsFinished();
	}

	/** A banner of {@code base} with these patterns, by their short names, all in {@code colour}. */
	private static ItemStack banner(Item base, DyeColor colour, String... patterns) {
		ListTag layers = new ListTag();
		for (String pattern : patterns) {
			CompoundTag layer = new CompoundTag();
			layer.putString("Pattern", pattern);
			layer.putInt("Color", colour.getId());
			layers.add(layer);
		}
		CompoundTag banner = new CompoundTag();
		banner.put("Patterns", layers);
		ItemStack stack = new ItemStack(base);
		BlockItem.setBlockEntityData(stack, BlockEntityType.BANNER, banner);
		return stack;
	}

	/** A point on the car, body frame, in the scene: its left is west, its front north. */
	private static Vec3 at(double x, double y, double z) {
		return new Vec3(X - x, 1 + OffRoader.SPEC.restHeight() + y, Z - z);
	}

	/** A wheel's hub, where it hangs at rest. */
	private static Vec3 wheel(int w) {
		boolean front = w < 2, left = w % 2 == 0;
		var spec = OffRoader.SPEC;
		return at(left ? spec.halfTrack : -spec.halfTrack, spec.hardpointY - (spec.travel - spec.restCompression),
			front ? spec.frontAxle : spec.rearAxle);
	}
}
