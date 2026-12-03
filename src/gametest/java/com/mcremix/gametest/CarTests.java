package com.mcremix.gametest;

import static com.mcremix.gametest.GT.p;

import org.joml.Vector3d;

import com.mcremix.McRemix;
import com.mcremix.car.CarNetwork;
import com.mcremix.car.OffRoader;
import com.mcremix.car.TreeTapBlock;
import com.mcremix.car.TreeTapBlockEntity;
import com.mcremix.car.physics.CarSpec;
import com.mcremix.car.physics.EngineSpec;
import com.mcremix.fluids.Chemical;
import com.mcremix.kinetics.WoodSpecies;
import com.mcremix.oil.EngineFuel;
import com.mcremix.registry.ModCar;
import com.mcremix.registry.ModFluids;
import com.mcremix.registry.ModOil;
import com.mcremix.registry.ModWoodBlocks;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.processing.basin.BasinBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.entity.BannerPatterns;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * The off-roader (0.48.0): set down where there's room, built up part by part in its order and taken apart again by a
 * wrench; a banner laid over its awning and taken down again (0.52.1); fuelled by the bucket; its chest opened by a
 * click on it or a sneaking one anywhere, a seat in front of it taking the click (0.74.0); chests of any wood fitted in
 * its trunk, one or a double of one wood, and wrenched back out (0.81.0); driven by the server,
 * braking, and running a mob down; set down in the ground, climbing out without being thrown or turned; dropped on its
 * side or roof, rolling back onto its wheels (0.53.3); followed where its driver's game takes it, within reason;
 * falling when dug out from under; and the tree tap, which drips latex into a basin from a living jungle tree only. Its
 * physics in more detail is checked off the game, on a bench of its own.
 */
@GameTestHolder(McRemix.ID)
@PrefixGameTestTemplate(false)
public class CarTests {
	static final BlockPos MIDDLE = p(8, 2, 8);

	/** A bare chassis set down on the floor at {@code at}, facing {@code yaw} (0: south). */
	static OffRoader car(GameTestHelper h, BlockPos at, float yaw) {
		Vec3 v = h.absoluteVec(Vec3.atBottomCenterOf(at));
		OffRoader car = OffRoader.place(h.getLevel(), v.x, v.y, v.z, yaw);
		h.getLevel().addFreshEntity(car);
		return car;
	}

	/** Clicks the car holding {@code held}, at a point in its own frame: x to its left, y up, z forward. */
	static InteractionResult use(OffRoader car, Player player, ItemStack held, double x, double y, double z) {
		player.setItemInHand(InteractionHand.MAIN_HAND, held);
		Vector3d at = car.toWorld(x, y, z, new Vector3d());
		return car.interactAt(player, new Vec3(at.x - car.getX(), at.y - car.getY(), at.z - car.getZ()),
			InteractionHand.MAIN_HAND);
	}

	static java.util.List<OffRoader> cars(GameTestHelper h) {
		return h.getLevel().getEntitiesOfClass(OffRoader.class, new AABB(h.absolutePos(p(8, 2, 8))).inflate(8));
	}

	static TestPlayer survival(GameTestHelper h) {
		TestPlayer player = GT.player(h, p(3, 2, 3));
		player.setGameMode(GameType.SURVIVAL);
		return player;
	}

	/** A light blue banner with a white flower on it. */
	static ItemStack flowers() {
		CompoundTag layer = new CompoundTag();
		layer.putString("Pattern", "flo");
		layer.putInt("Color", DyeColor.WHITE.getId());
		ListTag layers = new ListTag();
		layers.add(layer);
		CompoundTag banner = new CompoundTag();
		banner.put("Patterns", layers);
		ItemStack stack = new ItemStack(Items.LIGHT_BLUE_BANNER);
		BlockItem.setBlockEntityData(stack, BlockEntityType.BANNER, banner);
		return stack;
	}

	static float yaw(OffRoader car) {
		Vector3d f = new org.joml.Quaterniond(car.rotation.x, car.rotation.y, car.rotation.z, car.rotation.w)
			.transform(new Vector3d(0, 0, 1));
		return (float) Math.toDegrees(-Math.atan2(f.x, f.z));
	}

	@GameTest(template = GT.PLATFORM, timeoutTicks = 20)
	public static void aChassisGoesDownOnlyWhereTheCarFits(GameTestHelper h) {
		TestPlayer player = survival(h);
		// boxed in by a wall across its front: no room
		for (int x = 6; x <= 10; x++)
			h.setBlock(p(x, 3, 10), Blocks.STONE);
		InteractionResult walled = GT.click(h, player, p(8, 1, 8), Direction.UP, 0, ModCar.CHASSIS.asStack());
		h.assertTrue(walled == InteractionResult.FAIL, "set down into a wall: " + walled);
		h.assertTrue(player.getMainHandItem().getCount() == 1, "a chassis that didn't go down was used up");
		h.assertTrue(cars(h).isEmpty(), "a car in the wall");
		h.assertTrue(player.actionBar.isEmpty(), "and say nothing (no pop-up), said " + player.actionBar);
		// in the open
		for (int x = 6; x <= 10; x++)
			h.setBlock(p(x, 3, 10), Blocks.AIR);
		InteractionResult open = GT.click(h, player, p(8, 1, 8), Direction.UP, 0, ModCar.CHASSIS.asStack());
		h.assertTrue(open.consumesAction(), "not set down in the open: " + open);
		var cars = cars(h);
		h.assertTrue(cars.size() == 1 && cars.get(0).parts() == 0, "not one bare chassis: " + cars.size());
		h.assertTrue(player.getMainHandItem().isEmpty(), "the chassis wasn't used up");
		h.succeed();
	}

	@GameTest(template = GT.PLATFORM, timeoutTicks = 20)
	public static void partsGoOnInTheirOrder(GameTestHelper h) {
		TestPlayer player = survival(h);
		OffRoader car = car(h, MIDDLE, 0);
		// a seat wants a body to sit in
		use(car, player, AllBlocks.SEATS.get(DyeColor.RED).asStack(), 0.4, 0.3, -0.2);
		h.assertFalse(car.hasSeat(0), "a seat went on a bare chassis");
		// each wheel goes where it was clicked on
		CarSpec spec = OffRoader.SPEC;
		double hubY = spec.hardpointY - (spec.travel - spec.restCompression);
		double[][] hubs = { { spec.halfTrack, spec.frontAxle }, { -spec.halfTrack, spec.frontAxle },
			{ spec.halfTrack, spec.rearAxle }, { -spec.halfTrack, spec.rearAxle } };
		for (int w = 0; w < 4; w++) {
			ItemStack wheel = ModCar.WHEEL.asStack();
			use(car, player, wheel, hubs[w][0] * 1.2, hubY, hubs[w][1]);
			h.assertTrue(car.hasWheel(w) && wheel.isEmpty(), "wheel " + w + " didn't go on where it was clicked");
		}
		// a diesel won't go in (0.66.0), and it says so; the Gasoline Engine block itself does
		ItemStack diesel = ModOil.DIESEL_ENGINE.asStack();
		use(car, player, diesel, 0, 0.5, 1.2);
		h.assertTrue(!car.has(OffRoader.ENGINE) && diesel.getCount() == 1, "a diesel engine went in");
		h.assertTrue(said(player, "[esoterra_core.offroader.not_diesel]"), "it didn't say it won't take a diesel");
		ItemStack engine = ModOil.GASOLINE_ENGINE.asStack();
		use(car, player, engine, 0, 0.5, 1.2);
		h.assertTrue(car.has(OffRoader.ENGINE) && engine.isEmpty(), "the gasoline engine didn't go in");
		ItemStack body = ModCar.BODY.asStack();
		use(car, player, body, 0, 0.5, 0);
		h.assertTrue(car.has(OffRoader.BODY) && body.isEmpty(), "the body didn't go on");
		// seats, where they were clicked
		use(car, player, AllBlocks.SEATS.get(DyeColor.RED).asStack(), -0.4, 0.3, -1.25);
		use(car, player, AllBlocks.SEATS.get(DyeColor.BLUE).asStack(), 0.4, 0.3, -0.2);
		h.assertTrue(car.seat(3) == DyeColor.RED && car.seat(0) == DyeColor.BLUE && !car.hasSeat(1),
			"seats not where they were clicked: " + car.seat(0) + " " + car.seat(3));
		// once the body's on, the engine can't go in
		OffRoader other = car(h, p(8, 2, 2), 0);
		use(other, player, ModCar.BODY.asStack(), 0, 0.5, 0);
		ItemStack late = ModOil.GASOLINE_ENGINE.asStack();
		use(other, player, late, 0, 0.5, 1.2);
		h.assertTrue(!other.has(OffRoader.ENGINE) && late.getCount() == 1, "the engine went in under a body");
		h.succeed();
	}

	@GameTest(template = GT.PLATFORM, timeoutTicks = 20)
	public static void aWrenchTakesItApartAgain(GameTestHelper h) {
		TestPlayer player = survival(h);
		OffRoader car = car(h, MIDDLE, 0);
		car.fitEverything(DyeColor.BROWN, 0);
		for (int i = 0; i < 20 && (car.parts() != 0 || car.hasSeat(0) || car.hasSeat(1) || car.hasSeat(2)
			|| car.hasSeat(3)); i++)
			use(car, player, AllItems.WRENCH.asStack(), 0, 0.3, 0);
		h.assertTrue(car.parts() == 0, "parts left on: " + car.parts());
		h.assertTrue(GT.count(player, AllBlocks.SEATS.get(DyeColor.BROWN).asItem()) == 4, "seats not given back");
		h.assertTrue(GT.count(player, ModCar.WHEEL.get()) == 4, "wheels not given back");
		h.assertTrue(GT.count(player, ModOil.GASOLINE_ENGINE.asItem()) == 1 && GT.count(player, ModCar.BODY.get()) == 1,
			"engine or body not given back");
		h.assertTrue(GT.count(player, Items.CHEST) == 2 && !car.hasChest(), "its two chests not given back");
		// sneaking, it picks up the bare chassis
		player.setShiftKeyDown(true);
		use(car, player, AllItems.WRENCH.asStack(), 0, 0.3, 0);
		h.assertTrue(car.isRemoved() && GT.count(player, ModCar.CHASSIS.get()) == 1, "the chassis wasn't picked up");
		h.succeed();
	}

	@GameTest(template = GT.PLATFORM, timeoutTicks = 20)
	public static void aBannerLiesOverTheAwningAndComesBackOff(GameTestHelper h) {
		TestPlayer player = survival(h);
		OffRoader car = car(h, MIDDLE, 0);
		ItemStack early = flowers();
		use(car, player, early, 0, 1.4, -0.7);
		h.assertTrue(car.banner().isEmpty() && early.getCount() == 1, "a banner went on with no body to lie on");
		car.fitEverything(null, 0);
		ItemStack banner = flowers();
		use(car, player, banner, 0, 1.4, -0.7);
		h.assertTrue(banner.isEmpty() && ItemStack.isSameItemSameTags(car.banner(), flowers()),
			"the banner wasn't laid over the awning: " + car.banner());
		// its cloth, then its flower, as a banner draws them
		var layers = car.bannerPatterns();
		h.assertTrue(layers.size() == 2 && layers.get(0).getSecond() == DyeColor.LIGHT_BLUE
			&& layers.get(1).getSecond() == DyeColor.WHITE && layers.get(1).getFirst().is(BannerPatterns.FLOWER),
			"the banner's patterns weren't read: " + layers);
		// another banner takes its place, and the first comes back
		ItemStack red = new ItemStack(Items.RED_BANNER);
		use(car, player, red, 0, 1.4, -0.7);
		h.assertTrue(red.isEmpty() && car.banner().is(Items.RED_BANNER)
			&& GT.count(player, Items.LIGHT_BLUE_BANNER) == 1, "the first banner wasn't given back for the second");
		// kept through saving and loading
		OffRoader copy = ModCar.OFF_ROADER.get().create(h.getLevel());
		copy.load(car.saveWithoutId(new CompoundTag()));
		h.assertTrue(copy.banner().is(Items.RED_BANNER), "the banner was lost on loading: " + copy.banner());
		// dye takes it down to paint the awning
		use(car, player, new ItemStack(Items.GREEN_DYE), 0, 1.4, -0.7);
		h.assertTrue(car.banner().isEmpty() && car.paint() == DyeColor.GREEN
			&& GT.count(player, Items.RED_BANNER) == 1, "dye didn't take the banner down to paint the awning");
		// a wrench at the roof takes it off before any seat
		use(car, player, flowers(), 0, 1.4, -0.7);
		use(car, player, AllItems.WRENCH.asStack(), 0, 1.4, -0.7);
		h.assertTrue(car.banner().isEmpty() && car.hasSeat(0) && car.hasSeat(1) && car.hasSeat(2) && car.hasSeat(3)
			&& GT.count(player, Items.LIGHT_BLUE_BANNER) == 2, "the wrench didn't take the banner off first");
		// and the body brings it with it
		use(car, player, flowers(), 0, 1.4, -0.7);
		car.forPonder(OffRoader.ALL_WHEELS | OffRoader.ENGINE | OffRoader.BODY, 0, null);
		car.setChests(ItemStack.EMPTY);
		use(car, player, AllItems.WRENCH.asStack(), 0, 0.3, -0.6);
		h.assertTrue(!car.has(OffRoader.BODY) && car.banner().isEmpty()
			&& GT.count(player, Items.LIGHT_BLUE_BANNER) == 3, "the banner didn't come off with the body");
		h.succeed();
	}

	@GameTest(template = GT.PLATFORM, timeoutTicks = 20)
	public static void itTakesGasolineByTheBucketAndOpensItsChestSneaking(GameTestHelper h) {
		TestPlayer player = survival(h);
		OffRoader car = car(h, MIDDLE, 0);
		car.fitEverything(null, 0);
		use(car, player, ModFluids.chemical(Chemical.GASOLINE).bucket().asStack(), 0.9, 0.3, -1.5);
		h.assertTrue(Math.abs(car.tankFuel() - 1000) < 1, "a bucket of gasoline didn't go in: " + car.tankFuel());
		h.assertTrue(player.getMainHandItem().is(Items.BUCKET), "the bucket wasn't emptied");
		InteractionResult water = use(car, player, new ItemStack(Items.WATER_BUCKET), 0.9, 0.3, -1.5);
		h.assertTrue(Math.abs(car.tankFuel() - 1000) < 1 && player.getMainHandItem().is(Items.WATER_BUCKET),
			"it took water: " + water);
		player.setShiftKeyDown(true);
		use(car, player, ItemStack.EMPTY, 0.9, 0.3, 1.5);
		h.assertTrue(player.containerMenu instanceof ChestMenu menu && menu.getRowCount() == 6
			&& menu.getContainer() == car.chest(), "a sneaking click on its front didn't open its double chest");
		h.succeed();
	}

	/** Clicks the car empty-handed with {@code player}'s eyes at one point in its frame, looking at another. */
	static InteractionResult look(OffRoader car, Player player, double ex, double ey, double ez, double tx, double ty,
		double tz) {
		Vector3d eye = car.toWorld(ex, ey, ez, new Vector3d());
		player.moveTo(eye.x, eye.y - player.getEyeHeight(), eye.z, 0, 0);
		// near enough where the line meets its box on the way
		return use(car, player, ItemStack.EMPTY, ex + (tx - ex) * 0.9, ey + (ty - ey) * 0.9, ez + (tz - ez) * 0.9);
	}

	/**
	 * Its chest (0.74.0, Taran: "Can you make the round object in the back of the off-roader a chest instead?"; a
	 * double one since 0.81.0): a click aimed at it opens its six rows, its lid up until it is shut again; one aimed at
	 * a seat in front of it sits down there instead, and sat there the inventory key opens it; a bare chassis has none;
	 * and what is in it, to its last slot, is kept through saving, with its chests' wood.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 20)
	public static void aClickOnItsChestOpensIt(GameTestHelper h) {
		OffRoader car = car(h, MIDDLE, 0);
		car.fitEverything(null, 0);
		TestPlayer player = survival(h);
		double chestY = OffRoader.CHEST_Y + OffRoader.CHEST_HEIGHT / 2;
		// from behind, standing on the ground (its frame is 1.4 m up)
		InteractionResult click = look(car, player, 0, 0.22, -4, 0, chestY, OffRoader.CHEST_Z);
		h.assertTrue(click.consumesAction() && player.containerMenu instanceof ChestMenu menu
			&& menu.getRowCount() == 6 && menu.getContainer() == car.chest(), "a click on its chest didn't open it");
		h.assertTrue(car.chestOpen() && player.getVehicle() == null, "its lid didn't lift, or it sat down instead");
		player.closeContainer();
		h.assertFalse(car.chestOpen(), "its lid stayed up once it was shut");
		// over the front seats, through the back left one at the chest behind it: it sits there
		look(car, player, 0.6, 1.3, -0.4, 0.1, 0.7, OffRoader.CHEST_Z);
		h.assertTrue(player.getVehicle() == car && car.rider(2) == player
			&& !(player.containerMenu instanceof ChestMenu), "a click through a seat opened the chest behind it");
		// sat in it, the inventory key opens it
		car.openCustomInventoryScreen(player);
		h.assertTrue(player.containerMenu instanceof ChestMenu menu && menu.getContainer() == car.chest(),
			"sat in it, the inventory key didn't open its chest");
		player.closeContainer();
		// a bare chassis has no chest, sneaking or not
		OffRoader bare = car(h, p(8, 2, 2), 0);
		TestPlayer other = survival(h);
		other.setShiftKeyDown(true);
		use(bare, other, ItemStack.EMPTY, 0, 0.5, OffRoader.CHEST_Z);
		h.assertFalse(other.containerMenu instanceof ChestMenu, "a bare chassis opened a chest");
		// all 54 slots kept, and its chests
		int last = OffRoader.CHEST_SLOTS * OffRoader.CHESTS - 1;
		car.chest().setItem(last, new ItemStack(Items.DIAMOND, 5));
		OffRoader copy = ModCar.OFF_ROADER.get().create(h.getLevel());
		copy.load(car.saveWithoutId(new CompoundTag()));
		h.assertTrue(copy.chest().getContainerSize() == 54 && copy.chest().getItem(last).is(Items.DIAMOND)
			&& copy.chest().getItem(last).getCount() == 5, "its last slot was lost on loading");
		h.assertTrue(copy.chestCount() == 2 && copy.chests().is(Items.CHEST), "its chests were lost on loading");
		h.succeed();
	}

	/**
	 * Chests in its trunk (0.81.0, Taran: "Can you make it a double chest, have it be lower into the trunk, and let it
	 * be any one of the new chests for different wood types?"): none goes in without a body; a spruce one stands there
	 * alone, three rows, and a birch one won't join it; a second spruce one makes them a double, six rows, and a third
	 * won't go in. A wrench takes the last one back out, what was in it spilling out and the first one's things kept,
	 * then the first; with none left nothing opens, sneaking or from a seat, and the body comes off.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 20)
	public static void chestsOfAnyWoodGoInItsTrunk(GameTestHelper h) {
		TestPlayer player = survival(h);
		OffRoader car = car(h, MIDDLE, 0);
		Item spruce = ModWoodBlocks.get(ModWoodBlocks.Kind.CHEST, WoodSpecies.SPRUCE).asItem();
		Item birch = ModWoodBlocks.get(ModWoodBlocks.Kind.CHEST, WoodSpecies.BIRCH).asItem();
		ItemStack early = new ItemStack(spruce);
		use(car, player, early, 0, 0.5, OffRoader.CHEST_Z);
		h.assertTrue(!car.hasChest() && early.getCount() == 1, "a chest went in with no body to stand in");
		car.forPonder(OffRoader.ALL_WHEELS | OffRoader.ENGINE | OffRoader.BODY, 2, null);
		ItemStack first = new ItemStack(spruce, 3);
		use(car, player, first, 0, 0.5, OffRoader.CHEST_Z);
		h.assertTrue(car.chestCount() == 1 && car.chests().is(spruce) && first.getCount() == 2,
			"a spruce chest didn't go in: " + car.chests());
		player.setShiftKeyDown(true);
		use(car, player, ItemStack.EMPTY, 0.9, 0.3, 1.5);
		h.assertTrue(player.containerMenu instanceof ChestMenu menu && menu.getRowCount() == 3,
			"one chest didn't open three rows");
		player.closeContainer();
		player.setShiftKeyDown(false);
		ItemStack other = new ItemStack(birch);
		use(car, player, other, 0, 0.5, OffRoader.CHEST_Z);
		h.assertTrue(car.chestCount() == 1 && car.chests().is(spruce) && other.getCount() == 1,
			"a birch chest went in beside a spruce one");
		use(car, player, first, 0, 0.5, OffRoader.CHEST_Z);
		h.assertTrue(car.chestCount() == 2 && car.chests().is(spruce) && first.getCount() == 1,
			"a second spruce chest didn't make it a double");
		use(car, player, first, 0, 0.5, OffRoader.CHEST_Z);
		h.assertTrue(car.chestCount() == 2 && first.getCount() == 1, "a third chest went in");
		player.setShiftKeyDown(true);
		use(car, player, ItemStack.EMPTY, 0.9, 0.3, 1.5);
		h.assertTrue(player.containerMenu instanceof ChestMenu menu && menu.getRowCount() == 6,
			"two chests didn't open six rows");
		player.setShiftKeyDown(false);
		// the wrench, at the chest: the second chest comes out with what was in it, shutting it on its looker
		car.chest().setItem(3, new ItemStack(Items.EMERALD, 2));
		car.chest().setItem(OffRoader.CHEST_SLOTS + 4, new ItemStack(Items.DIAMOND, 7));
		use(car, player, AllItems.WRENCH.asStack(), 0, 0.5, OffRoader.CHEST_Z);
		h.assertTrue(car.chestCount() == 1 && GT.count(player, spruce) == 1, "the wrench didn't take a chest out");
		// a player in the world has it shut at once; this one isn't in it, so its six rows are no longer valid, which
		// shuts them on a player's next tick
		h.assertFalse(player.containerMenu instanceof ChestMenu menu && menu.stillValid(player),
			"its menu stayed open with a chest gone");
		player.closeContainer();
		h.assertTrue(car.chest().getItem(3).is(Items.EMERALD) && car.chest().getItem(OffRoader.CHEST_SLOTS + 4)
			.isEmpty(), "the first chest's things went, or the second's stayed");
		var dropped = h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(h.absolutePos(MIDDLE)).inflate(4));
		h.assertTrue(dropped.stream().anyMatch(e -> e.getItem().is(Items.DIAMOND) && e.getItem().getCount() == 7),
			"the second chest's diamonds didn't spill out");
		// with seats in, the body stays: the first chest comes out next, its emeralds with it
		use(car, player, AllItems.WRENCH.asStack(), 0, 0.5, OffRoader.CHEST_Z);
		h.assertTrue(!car.hasChest() && car.has(OffRoader.BODY) && GT.count(player, spruce) == 2,
			"the wrench didn't take the last chest out");
		h.assertTrue(car.chest().getItem(3).isEmpty(), "the first chest's emeralds stayed in an empty trunk");
		player.setShiftKeyDown(true);
		use(car, player, ItemStack.EMPTY, 0.9, 0.3, 1.5);
		h.assertFalse(player.containerMenu instanceof ChestMenu, "a trunk with no chest opened");
		player.setShiftKeyDown(false);
		look(car, player, 0.6, 1.3, -0.4, -0.4, 0.5, -0.2);
		car.openCustomInventoryScreen(player);
		h.assertTrue(player.getVehicle() == car && !(player.containerMenu instanceof ChestMenu),
			"sat in a car with no chest, the inventory key opened one");
		dropped.forEach(Entity::discard);
		h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(h.absolutePos(MIDDLE)).inflate(4))
			.forEach(Entity::discard);
		h.succeed();
	}

	/**
	 * Its engine is a Gasoline Engine (0.66.0, Taran: "Can you make the off-roader take a gasoline engine rather than
	 * adding its own? It would take a gasoline engine and not accept a diesel engine."): the block goes in as it is and
	 * runs the car on the V6's numbers. Its tank takes gasoline or naphtha and refuses diesel and kerosene, saying what
	 * it wants, engine in or not. A wrench gives the engine back as the block, the gasoline staying in the tank, and
	 * saved and loaded, it is still there.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 20)
	public static void itTakesAGasolineEngineAndRunsOnGasoline(GameTestHelper h) {
		TestPlayer player = survival(h);
		OffRoader car = car(h, MIDDLE, 0);
		car.forPonder(OffRoader.ALL_WHEELS, 0, null);
		ItemStack v6 = ModOil.GASOLINE_ENGINE.asStack();
		use(car, player, v6, 0, 0.5, 1.2);
		h.assertTrue(car.has(OffRoader.ENGINE) && v6.isEmpty() && car.engineSpec() == EngineSpec.GASOLINE
			&& car.engineFuel() == EngineFuel.GASOLINE, "the gasoline engine didn't go in: " + car.parts());
		for (Chemical wrong : new Chemical[] { Chemical.DIESEL, Chemical.KEROSENE }) {
			player.actionBar.clear();
			ItemStack bucket = ModFluids.chemical(wrong).bucket().asStack();
			use(car, player, bucket, 0.9, 0.3, -1.5);
			h.assertTrue(car.tankFuel() == 0 && player.getMainHandItem().is(bucket.getItem()),
				"its tank took " + wrong + ": " + car.tankFuel());
			h.assertTrue(said(player, "[esoterra_core.offroader.wrong_fuel]"), "it didn't say it wants gasoline");
		}
		use(car, player, ModFluids.chemical(Chemical.GASOLINE).bucket().asStack(), 0.9, 0.3, -1.5);
		use(car, player, ModFluids.chemical(Chemical.NAPHTHA).bucket().asStack(), 0.9, 0.3, -1.5);
		h.assertTrue(Math.abs(car.tankFuel() - 2000) < 1, "gasoline and naphtha didn't go in: " + car.tankFuel());
		// the wrench gives the engine back as the block; the gasoline stays, and still keeps diesel out
		use(car, player, AllItems.WRENCH.asStack(), 0, OffRoader.ENGINE_Y, OffRoader.ENGINE_Z);
		h.assertTrue(!car.has(OffRoader.ENGINE) && GT.count(player, ModOil.GASOLINE_ENGINE.asItem()) == 1,
			"the wrench didn't give the gasoline engine back: " + car.parts());
		OffRoader copy = ModCar.OFF_ROADER.get().create(h.getLevel());
		copy.load(car.saveWithoutId(new CompoundTag()));
		h.assertTrue(Math.abs(copy.tankFuel() - 2000) < 1, "the tank's gasoline was lost on loading");
		player.actionBar.clear();
		use(car, player, ModFluids.chemical(Chemical.DIESEL).bucket().asStack(), 0.9, 0.3, -1.5);
		h.assertTrue(Math.abs(car.tankFuel() - 2000) < 1 && said(player, "[esoterra_core.offroader.wrong_fuel]"),
			"with no engine in, it took diesel: " + car.tankFuel());
		h.succeed();
	}

	/** Whether {@code player} was told something with {@code key} in it, over their hotbar. */
	static boolean said(TestPlayer player, String key) {
		return player.actionBar.stream().anyMatch(m -> Keys.of(m).contains(key));
	}

	@GameTest(template = GT.PLATFORM, timeoutTicks = 140)
	public static void itDrivesStraightAndBrakesToAStop(GameTestHelper h) {
		OffRoader car = car(h, p(8, 2, 2), 0);
		car.fitEverything(null, 2000);
		double startZ = car.getZ();
		car.testDrive(1, 0, false);
		// on the brake (held on, it would back up) until nearly stopped, then hands off: it holds itself still
		int[] phase = { 0 };
		h.onEachTick(() -> {
			if (phase[0] == 1 && car.speed() < 1) {
				car.testDrive(0, 0, false);
				phase[0] = 2;
			}
		});
		h.runAfterDelay(40, () -> {
			h.assertTrue(car.getZ() - startZ > 4, "it didn't get going: " + (car.getZ() - startZ));
			h.assertTrue(Math.abs(yaw(car)) < 3, "it pulled to a side: " + yaw(car));
			h.assertTrue(car.tankFuel() < 2000, "it burnt no fuel");
			car.testDrive(-1, 0, false);
			phase[0] = 1;
		});
		h.runAfterDelay(120, () -> {
			h.assertTrue(phase[0] == 2, "the brakes didn't slow it");
			h.assertTrue(car.speed() < 0.3, "it didn't stop: " + car.speed());
			h.succeed();
		});
	}

	@GameTest(template = GT.PLATFORM, timeoutTicks = 120)
	public static void itRunsDownAMobInItsWay(GameTestHelper h) {
		OffRoader car = car(h, p(8, 2, 1), 0);
		car.fitEverything(null, 2000);
		Pig pig = h.spawn(EntityType.PIG, p(8, 2, 12));
		pig.setNoAi(true);
		car.testDrive(1, 0, false);
		h.succeedWhen(() -> {
			h.assertTrue(pig.getHealth() < pig.getMaxHealth(), "the pig wasn't hit");
			// the handbrake on, so it doesn't drive on into other tests
			car.testDrive(0, 0, true);
		});
	}

	@GameTest(template = GT.PLATFORM, timeoutTicks = 80)
	public static void setDownInTheGroundItClimbsOutStraight(GameTestHelper h) {
		OffRoader car = car(h, MIDDLE, 0);
		car.fitEverything(null, 0);
		double rest = car.getY();
		// as /summon can leave it: its frame and wheels half a block into the floor
		car.setPos(car.getX(), rest - 0.7, car.getZ());
		double[] highest = { Double.NEGATIVE_INFINITY };
		h.onEachTick(() -> highest[0] = Math.max(highest[0], car.getY()));
		h.runAfterDelay(70, () -> {
			h.assertTrue(Math.abs(car.getY() - rest) < 0.1, "not back at rest: " + (car.getY() - rest));
			h.assertTrue(highest[0] < rest + 0.5, "thrown up out of the ground: " + (highest[0] - rest));
			h.assertTrue(Math.abs(yaw(car)) < 1, "turned as it climbed out: " + yaw(car));
			h.succeed();
		});
	}

	static float pitch(OffRoader car) {
		Vector3d f = new org.joml.Quaterniond(car.rotation.x, car.rotation.y, car.rotation.z, car.rotation.w)
			.transform(new Vector3d(0, 0, 1));
		return (float) Math.toDegrees(Math.asin(Math.max(-1, Math.min(1, f.y))));
	}

	@GameTest(template = GT.PLATFORM, timeoutTicks = 240)
	public static void itClimbsABlockyHillWithoutRearingOver(GameTestHelper h) {
		// up from a standstill: one up per two along, then a steep bit of one along, then onto the top (0.50.1: a wheel
		// off the ground kept pushing on its bump stop, and once the nose had reared the throttle flipped it over)
		int[][] steps = { { 6, 7, 1 }, { 8, 8, 2 }, { 9, 15, 3 } };
		for (int[] s : steps)
			for (int z = s[0]; z <= s[1]; z++)
				for (int x = 4; x <= 12; x++)
					for (int y = 2; y < 2 + s[2]; y++)
						h.setBlock(p(x, y, z), y == 1 + s[2] ? Blocks.GRASS_BLOCK : Blocks.DIRT);
		OffRoader car = car(h, p(8, 2, 2), 0);
		car.fitEverything(null, 2000);
		double startY = car.getY();
		double[] steepest = { 0 };
		h.onEachTick(() -> steepest[0] = Math.max(steepest[0], Math.abs(pitch(car))));
		car.testDrive(1, 0, false);
		h.succeedWhen(() -> {
			h.assertTrue(steepest[0] < 65, "it reared up to " + steepest[0] + " degrees");
			h.assertTrue(car.getY() - startY > 2.8, "not up the hill: " + (car.getY() - startY));
			h.assertTrue(Math.abs(pitch(car)) < 8, "not level on top: " + pitch(car));
			// the handbrake on, so it doesn't drive on into other tests
			car.testDrive(0, 0, true);
		});
	}

	/** What a driver's game sends after rolling the car {@code ahead} m on at {@code speed} m/s, feeling a jolt. */
	static CarNetwork.DriveState drivenOn(OffRoader car, double ahead, double speed, double jolt) {
		CarNetwork.DriveState s = new CarNetwork.DriveState();
		s.id = car.getId();
		Vector3d f = car.sim.forward(new Vector3d());
		s.x = car.getX() + f.x * ahead;
		s.y = car.getY();
		s.z = car.getZ() + f.z * ahead;
		var q = car.sim.body.rot;
		s.qx = (float) q.x;
		s.qy = (float) q.y;
		s.qz = (float) q.z;
		s.qw = (float) q.w;
		s.vx = (float) (f.x * speed);
		s.vz = (float) (f.z * speed);
		s.rpm = 1500;
		s.burnt = 0.01f;
		s.jolt = (float) jolt;
		s.traction = 1;
		s.gear = 1;
		for (int i = 0; i < 4; i++) {
			s.extension[i] = (float) (OffRoader.SPEC.travel - OffRoader.SPEC.restCompression);
			s.spin[i] = (float) (speed / OffRoader.SPEC.wheelRadius);
		}
		return s;
	}

	@GameTest(template = GT.PLATFORM, timeoutTicks = 40)
	public static void theServerFollowsWhereItsDriversGameTookIt(GameTestHelper h) {
		OffRoader car = car(h, p(8, 2, 3), 0);
		car.fitEverything(null, 2000);
		TestPlayer driver = survival(h);
		h.assertTrue(driver.startRiding(car) && car.driver() == driver, "no one at the wheel");
		double startZ = car.getZ();
		// its game says it rolled on half a metre each tick, for a second
		int[] sent = { 0 };
		h.onEachTick(() -> {
			if (sent[0] < 20) {
				sent[0]++;
				car.acceptDrive(drivenOn(car, 0.5, 10, 0));
			}
		});
		h.runAfterDelay(25, () -> {
			h.assertTrue(Math.abs(car.getZ() - startZ - 10) < 0.01, "the server didn't follow: " + (car.getZ() - startZ));
			h.assertTrue(car.tankFuel() < 2000, "it burnt nothing");
			int cm = driver.stats.getOrDefault(Stats.CUSTOM.get(ModCar.DRIVEN.get()), 0);
			h.assertTrue(Math.abs(cm - 1000) <= 20, "its driver wasn't counted 10 m driven: " + cm + " cm");
			// a hundred metres in a tick is further than it goes
			double z = car.getZ();
			car.acceptDrive(drivenOn(car, 100, 10, 0));
			h.assertTrue(Math.abs(car.getZ() - z) < 1e-6, "it took a hundred metres in a tick");
			h.succeed();
		});
	}

	@GameTest(template = GT.PLATFORM, timeoutTicks = 20)
	public static void itFeelsAJoltNoHarderThanItsSpeedChanged(GameTestHelper h) {
		OffRoader car = car(h, p(8, 2, 3), 0);
		car.fitEverything(null, 2000);
		TestPlayer driver = survival(h);
		driver.startRiding(car);
		Pig pig = h.spawn(EntityType.PIG, p(3, 2, 8));
		h.assertTrue(pig.startRiding(car), "the pig didn't get in");
		car.acceptDrive(drivenOn(car, 0.5, 10, 0));
		// its driver's game says it crashed, going on at the same speed
		car.acceptDrive(drivenOn(car, 0.5, 10, 40));
		h.runAfterDelay(2, () -> {
			h.assertTrue(pig.getHealth() == pig.getMaxHealth(), "hurt by a crash at a steady speed");
			// a stop from 10 m/s in a tick, though, hurts
			car.acceptDrive(drivenOn(car, 0, 0, 10));
		});
		h.runAfterDelay(4, () -> {
			h.assertTrue(pig.getHealth() < pig.getMaxHealth(), "a stop from 10 m/s in a tick didn't hurt");
			h.succeed();
		});
	}

	/** Turns the car {@code roll} degrees about its length and lifts it clear of the floor, as a crash might throw it. */
	static void tip(OffRoader car, double roll) {
		var b = car.sim.body;
		b.rot.rotateZ(Math.toRadians(roll));
		b.pos.y += 1.6;
		b.vel.zero();
		b.spin.zero();
		b.updateFrame();
		car.setPos(b.pos.x, b.pos.y, b.pos.z);
		car.sim.wake();
	}

	/** Dropped on its side or its roof, it's back on its four wheels in a few seconds (0.53.3: bottom heavy). */
	static void rightsItself(GameTestHelper h, double roll) {
		OffRoader car = car(h, MIDDLE, 0);
		car.fitEverything(null, 0);
		tip(car, roll);
		boolean[] over = { false };
		h.onEachTick(() -> over[0] |= car.sim.up(new Vector3d()).y < 0.2);
		h.succeedWhen(() -> {
			h.assertTrue(over[0], "it never lay over");
			double up = car.sim.up(new Vector3d()).y;
			h.assertTrue(up > 0.95, "still tipped over: its up is " + up + " from the sky");
			for (var w : car.sim.wheels)
				h.assertTrue(w.grounded, "wheel " + w.index + " off the ground");
			h.assertTrue(car.sim.body.vel.length() < 0.2, "still moving");
		});
	}

	@GameTest(template = GT.PLATFORM, timeoutTicks = 160)
	public static void droppedOnItsSideItRollsBackOntoItsWheels(GameTestHelper h) {
		rightsItself(h, 90);
	}

	@GameTest(template = GT.PLATFORM, timeoutTicks = 200)
	public static void droppedOnItsRoofItRollsBackOntoItsWheels(GameTestHelper h) {
		rightsItself(h, 180);
	}

	@GameTest(template = GT.PLATFORM, timeoutTicks = 100)
	public static void aParkedCarFallsWhenItsGroundIsDugOut(GameTestHelper h) {
		for (int x = 6; x <= 10; x++)
			for (int z = 5; z <= 11; z++)
				h.setBlock(p(x, 2, z), Blocks.STONE);
		OffRoader car = car(h, p(8, 3, 8), 0);
		car.fitEverything(null, 0);
		double[] parked = { 0 };
		h.runAfterDelay(40, () -> {
			h.assertTrue(car.sim.asleep, "it never went still");
			parked[0] = car.getY();
			for (int x = 6; x <= 10; x++)
				for (int z = 5; z <= 11; z++)
					h.setBlock(p(x, 2, z), Blocks.AIR);
		});
		h.runAfterDelay(80, () -> {
			h.assertTrue(car.getY() < parked[0] - 0.8, "it hangs where its ground was: " + (car.getY() - parked[0]));
			h.succeed();
		});
	}

	@GameTest(template = GT.PLATFORM, timeoutTicks = 20)
	public static void aCreativeBlowLeavesWhatWasInItsChest(GameTestHelper h) {
		OffRoader car = car(h, MIDDLE, 0);
		car.fitEverything(null, 0);
		car.chest().setItem(0, new ItemStack(Items.DIAMOND, 3));
		car.chest().setItem(OffRoader.CHEST_SLOTS * OffRoader.CHESTS - 1, new ItemStack(Items.EMERALD, 4));
		TestPlayer player = GT.player(h, p(3, 2, 3));
		player.setGameMode(GameType.CREATIVE);
		h.assertTrue(car.hurt(player.damageSources().playerAttack(player), 1) && car.isRemoved(),
			"a creative blow didn't take it away");
		var dropped = h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(h.absolutePos(MIDDLE)).inflate(4));
		h.assertTrue(dropped.stream().anyMatch(e -> e.getItem().is(Items.DIAMOND) && e.getItem().getCount() == 3),
			"the diamonds in its chest went with it");
		h.assertTrue(dropped.stream().anyMatch(e -> e.getItem().is(Items.EMERALD) && e.getItem().getCount() == 4),
			"the emeralds in its second chest went with it");
		dropped.forEach(Entity::discard);
		h.succeed();
	}

	@GameTest(template = GT.PLATFORM, timeoutTicks = 20)
	public static void aRiderForcedInWithNoSeatGetsOut(GameTestHelper h) {
		OffRoader car = car(h, MIDDLE, 0);
		car.forPonder(OffRoader.ALL_WHEELS | OffRoader.ENGINE | OffRoader.BODY, 0, null);
		Pig pig = h.spawn(EntityType.PIG, p(3, 2, 3));
		h.assertTrue(pig.startRiding(car, true), "it couldn't be forced in");
		h.runAfterDelay(2, () -> {
			h.assertFalse(pig.isPassenger(), "it rides with no seat to sit in");
			h.succeed();
		});
	}

	/** A jungle trunk five high at x 8, z 8 with its own leaves on top, or placed ones; a tap on its west side. */
	static BlockPos tree(GameTestHelper h, boolean grown) {
		for (int y = 2; y <= 6; y++)
			h.setBlock(p(8, y, 8), Blocks.JUNGLE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS,
				Direction.Axis.Y));
		BlockState leaves = Blocks.JUNGLE_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, !grown)
			.setValue(LeavesBlock.DISTANCE, 1);
		for (int x = 7; x <= 9; x++)
			for (int z = 7; z <= 9; z++) {
				if (x != 8 || z != 8)
					h.setBlock(p(x, 6, z), leaves);
				h.setBlock(p(x, 7, z), leaves);
			}
		BlockPos tap = p(7, 3, 8);
		h.setBlock(tap, ModCar.TREE_TAP.getDefaultState().setValue(TreeTapBlock.FACING, Direction.WEST));
		h.setBlock(p(7, 2, 8), AllBlocks.BASIN.getDefaultState());
		return tap;
	}

	static int latex(GameTestHelper h) {
		BasinBlockEntity basin = (BasinBlockEntity) h.getBlockEntity(p(7, 2, 8));
		FluidStack in = basin.getTanks().getFirst().getPrimaryHandler().getFluid();
		return in.getFluid().isSame(ModFluids.chemical(Chemical.LATEX).source().get()) ? in.getAmount() : 0;
	}

	@GameTest(template = GT.PLATFORM, timeoutTicks = 200)
	public static void aTapOnALivingJungleTreeDripsLatexIntoABasin(GameTestHelper h) {
		tree(h, true);
		h.succeedWhen(() -> h.assertTrue(latex(h) >= TreeTapBlockEntity.PER_DRIP, "no latex in the basin"));
	}

	@GameTest(template = GT.PLATFORM, timeoutTicks = 260)
	public static void aTapGetsNothingFromLogsAndLeavesPlaced(GameTestHelper h) {
		BlockPos tap = tree(h, false);
		h.runAfterDelay(250, () -> {
			h.assertTrue(latex(h) == 0, "latex from placed logs and leaves: " + latex(h));
			h.assertFalse(((TreeTapBlockEntity) h.getBlockEntity(tap)).living(), "a placed tree counted as living");
			h.succeed();
		});
	}

	@GameTest(template = GT.PLATFORM, timeoutTicks = 20)
	public static void aTapGoesOnlyOnAJungleTrunksSide(GameTestHelper h) {
		TestPlayer player = survival(h);
		h.setBlock(p(4, 2, 4), Blocks.OAK_LOG);
		GT.click(h, player, p(4, 2, 4), Direction.WEST, 0.5, ModCar.TREE_TAP.asStack());
		GT.assertIs(h, p(3, 2, 4), Blocks.AIR);
		h.setBlock(p(8, 2, 4), Blocks.JUNGLE_LOG);
		GT.click(h, player, p(8, 2, 4), Direction.UP, 0, ModCar.TREE_TAP.asStack());
		GT.assertIs(h, p(8, 3, 4), Blocks.AIR);
		GT.click(h, player, p(8, 2, 4), Direction.WEST, 0.5, ModCar.TREE_TAP.asStack());
		GT.assertIs(h, p(7, 2, 4), ModCar.TREE_TAP.get());
		h.assertTrue(h.getBlockState(p(7, 2, 4)).getValue(TreeTapBlock.FACING) == Direction.WEST,
			"its spout doesn't face away from the trunk");
		// it comes off with the trunk
		h.setBlock(p(8, 2, 4), Blocks.AIR);
		GT.assertIs(h, p(7, 2, 4), Blocks.AIR);
		h.succeed();
	}

	@GameTest(template = GT.PLATFORM, timeoutTicks = 20)
	public static void theCarAndRubberRecipesLoad(GameTestHelper h) {
		var recipes = h.getLevel().getRecipeManager();
		for (String id : new String[] { "crafting/tree_tap", "mixing/raw_rubber", "mixing/rubber", "compacting/tyre",
			"mechanical_crafting/offroader_wheel", "mechanical_crafting/offroader_chassis",
			"mechanical_crafting/offroader_body" })
			h.assertTrue(recipes.byKey(McRemix.asResource(id)).isPresent(), "no recipe " + id);
		// no engines of its own since 0.66.0: it takes a Gasoline Engine
		for (String id : new String[] { "mechanical_crafting/offroader_engine",
			"mechanical_crafting/offroader_gasoline_engine" })
			h.assertTrue(recipes.byKey(McRemix.asResource(id)).isEmpty(), "a recipe left for " + id);
		h.assertTrue(h.getLevel().registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.DAMAGE_TYPE)
			.containsKey(McRemix.asResource("run_over")), "no run_over damage type");
		h.succeed();
	}
}
