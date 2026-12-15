package com.mcremix.ponder;

import com.mcremix.assembly.Blueprint;
import com.mcremix.blastfurnace.HotBlastStoveBlock;
import com.mcremix.blastfurnace.HotBlastStoveBlockEntity;
import com.mcremix.fluids.Chemical;
import com.mcremix.heat.HeatLevel;
import com.mcremix.oven.BeehiveOven;
import com.mcremix.oven.BeehiveOvenBlock;
import com.mcremix.oven.BeehiveOvenBlockEntity;
import com.mcremix.oven.BeehiveOvenBlockEntity.SlotState;
import com.mcremix.registry.ModBlocks;
import com.mcremix.registry.ModItems;
import com.mcremix.registry.ModOres;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllFluids;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.kinetics.mixer.MechanicalMixerBlockEntity;
import com.simibubi.create.content.processing.basin.BasinBlockEntity;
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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.items.ItemStackHandler;

/**
 * Ponder scenes for the beehive oven (0.112.0): building and firing one, coking coal in it, a basin on its chimney
 * mouth, and a hot blast stove's blast fanning it to Blazing (0.142.0). Each oven is faced west, its door and firebox to the front left, from its lowest north-west corner
 * (tools/gen_oven.py, ponder()). Ponder runs no server, so the scenes set its heart's brickwork, fire, gas and load as
 * the game would have them; the oven's own client side makes its smoke, flames and embers from those.
 */
public class OvenScenes {
	private static final Direction FACING = Direction.WEST;

	public static void intro(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("beehive_oven_intro", "Firing things in a Beehive Oven");
		scene.configureBasePlate(0, 0, 7);
		// smaller and lower, so the chimney and its smoke clear the title
		scene.scaleSceneView(0.7f);
		scene.setSceneOffsetY(-0.5f);
		Scenery.showPlate(scene, util, "beehive_oven/intro");
		scene.idle(5);

		Oven oven = new Oven(scene, util, util.grid().at(2, 1, 2));
		Selection bellows = util.select().fromTo(3, 1, 0, 3, 1, 1);
		Vec3 firebox = oven.at(BeehiveOven.FIREBOX_MOUTH);
		Vec3 door = oven.at(BeehiveOven.DOOR_MOUTH);
		Vec3 walls = util.vector().of(2.15, 3.05, 3.5);

		// laid a course at a time, of Fire Bricks; the last one in forms the oven
		Blueprint blueprint = BeehiveOven.BLUEPRINT;
		Assembling.unform(scene, blueprint, oven.origin, FACING);
		for (int y = 0; y < BeehiveOven.HEIGHT; y++) {
			scene.world().showSection(Assembling.layer(util, blueprint, oven.origin, FACING, y), Direction.DOWN);
			scene.idle(8);
		}
		Assembling.form(scene, blueprint, oven.origin, FACING, oven.whole);
		scene.idle(15);
		scene.overlay().showText(100)
			.attachKeyFrame()
			.text("Thirty-two Fire Bricks make a Beehive Oven: a footing, then three rings round a hollow middle, the lowest with a gap in front for its door")
			.pointAt(door)
			.placeNearTarget();
		scene.idle(110);

		scene.overlay().showControls(firebox, Pointing.LEFT, 25).rightClick().withItem(new ItemStack(Items.CHARCOAL));
		scene.idle(10);
		oven.fuel = new ItemStack(Items.CHARCOAL, 16);
		oven.update();
		scene.idle(20);
		scene.overlay().showControls(firebox, Pointing.LEFT, 40).rightClick().withItem(new ItemStack(Items.STICK));
		for (int rub = 0; rub < 6; rub++) {
			scene.effects().emitParticles(firebox.add(-0.1, 0, 0),
				scene.effects().simpleParticleEmitter(ParticleTypes.SMOKE, new Vec3(-0.01, 0.02, 0)), 1 + rub / 2, 1);
			scene.idle(5);
		}
		oven.light(HeatLevel.HOT);
		scene.overlay().showText(80)
			.attachKeyFrame()
			.text("Fuel goes in its firebox, low in the front. Hold a stick to it until it catches, or use flint and steel")
			.pointAt(firebox)
			.placeNearTarget();
		scene.idle(50);
		oven.warm(HeatLevel.WARM, 300);
		scene.idle(40);

		scene.overlay().showControls(walls.add(0, 0.6, 0), Pointing.DOWN, 50).withItem(AllItems.GOGGLES.asStack());
		scene.overlay().showText(100)
			.attachKeyFrame()
			.text("Its brickwork soaks up the heat slowly, about a level every half minute, and holds it long after. Charcoal and coal bring it to Hot")
			.pointAt(walls)
			.placeNearTarget();
		scene.idle(55);
		oven.warm(HeatLevel.HOT, 520);
		scene.idle(55);

		scene.overlay().showControls(door, Pointing.LEFT, 30).rightClick().withItem(ModOres.HEMATITE.asStack(16));
		scene.idle(10);
		oven.load(ModOres.HEMATITE.asStack(2), SlotState.TOO_COLD, HeatLevel.SEARING);
		scene.overlay().showText(90)
			.attachKeyFrame()
			.colored(PonderPalette.RED)
			.text("Sixteen pieces fire side by side on its floor, in at its door, its walls or down its chimney. Iron ore waits for Searing")
			.pointAt(door)
			.placeNearTarget();
		scene.idle(100);

		scene.world().showSection(bellows, Direction.SOUTH);
		scene.idle(15);
		scene.world().setKineticSpeed(bellows, 32);
		oven.fanned = true;
		oven.update();
		scene.idle(20);
		oven.warm(HeatLevel.SEARING, 760);
		oven.load(ModOres.HEMATITE.asStack(2), SlotState.FIRING, HeatLevel.SEARING);
		scene.overlay().showText(100)
			.attachKeyFrame()
			.colored(PonderPalette.GREEN)
			.text("A Bellows blowing into its footing fans the fire a level hotter, so charcoal reaches Searing. Coal Coke gets there on its own")
			.pointAt(util.vector().blockSurface(util.grid().at(3, 1, 2), Direction.NORTH))
			.placeNearTarget();
		scene.idle(110);

		oven.output = new ItemStack(ModItems.IRON_BLOOM.get(), 16);
		oven.load(ModOres.HEMATITE.asStack(1), SlotState.FIRING, HeatLevel.SEARING);
		scene.overlay().showControls(door, Pointing.LEFT, 40).rightClick();
		scene.overlay().showText(80)
			.attachKeyFrame()
			.text("What's done waits inside. Take it out with an empty hand, or set the oven on a hopper")
			.pointAt(door)
			.placeNearTarget();
		scene.idle(90);

		scene.overlay().showControls(firebox, Pointing.LEFT, 40).rightClick().withItem(new ItemStack(Items.IRON_SHOVEL));
		scene.idle(10);
		scene.world().setKineticSpeed(bellows, 0);
		oven.fanned = false;
		oven.lit = false;
		oven.update();
		scene.effects().emitParticles(firebox.add(-0.1, 0, 0),
			scene.effects().simpleParticleEmitter(ParticleTypes.SMOKE, new Vec3(-0.02, 0.03, 0)), 4, 2);
		scene.overlay().showText(100)
			.attachKeyFrame()
			.text("A Shovel puts the fire out and saves the fuel. The brickwork stays hot and keeps firing for a while, cooling as slowly as it warmed")
			.pointAt(door)
			.placeNearTarget();
		scene.idle(60);
		oven.output = new ItemStack(ModItems.IRON_BLOOM.get(), 32);
		oven.load(ItemStack.EMPTY, SlotState.IDLE, HeatLevel.COLD);
		oven.warm(HeatLevel.HOT, 580);
		scene.idle(60);
		scene.markAsFinished();
	}

	public static void coking(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("beehive_oven_coking", "Coking coal in a Beehive Oven");
		scene.configureBasePlate(0, 0, 7);
		scene.scaleSceneView(0.7f);
		scene.setSceneOffsetY(-0.5f);
		Scenery.showPlate(scene, util, "beehive_oven/coking");
		scene.idle(5);

		Oven oven = new Oven(scene, util, util.grid().at(2, 1, 2));
		Vec3 firebox = oven.at(BeehiveOven.FIREBOX_MOUTH);
		Vec3 door = oven.at(BeehiveOven.DOOR_MOUTH);
		Vec3 chimney = oven.at(BeehiveOven.CHIMNEY);
		Vec3 walls = util.vector().of(2.1, 3.3, 2.6);
		oven.fuel = new ItemStack(Items.CHARCOAL, 12);
		oven.light(HeatLevel.HOT);
		oven.warm(HeatLevel.HOT, 540);
		scene.world().showSection(oven.whole, Direction.DOWN);
		scene.idle(20);

		scene.overlay().showControls(walls, Pointing.LEFT, 30).rightClick().withItem(new ItemStack(Items.COAL, 64));
		scene.idle(10);
		oven.load(new ItemStack(Items.COAL, 4), SlotState.FIRING, HeatLevel.HOT);
		oven.gas = HeatLevel.HOT;
		oven.update();
		scene.overlay().showText(100)
			.attachKeyFrame()
			.text("Get it Hot, then charge it with coal: at its door, its walls or down its chimney. Coal clicked on its firebox is burnt as fuel instead")
			.pointAt(walls)
			.placeNearTarget();
		scene.idle(110);

		scene.overlay().showControls(firebox, Pointing.LEFT, 40).rightClick().withItem(new ItemStack(Items.IRON_SHOVEL));
		scene.idle(10);
		oven.lit = false;
		oven.update();
		scene.effects().emitParticles(firebox.add(-0.1, 0, 0),
			scene.effects().simpleParticleEmitter(ParticleTypes.SMOKE, new Vec3(-0.02, 0.03, 0)), 4, 2);
		scene.idle(15);
		scene.overlay().showText(110)
			.attachKeyFrame()
			.colored(PonderPalette.GREEN)
			.text("Coking coal gives off a gas that burns inside, flaring at the top. It keeps the oven Hot with its fire out: no fuel needed")
			.pointAt(chimney)
			.placeNearTarget();
		scene.idle(120);

		oven.output = new ItemStack(ModItems.COAL_COKE.get(), 40);
		oven.load(new ItemStack(Items.COAL, 1), SlotState.FIRING, HeatLevel.HOT);
		scene.overlay().showControls(door, Pointing.LEFT, 40).rightClick();
		scene.overlay().showText(100)
			.attachKeyFrame()
			.text("Sixty-four coal to a charge, sixteen coking at once. Take the coke with an empty hand, or set the oven on a hopper")
			.pointAt(door)
			.placeNearTarget();
		scene.idle(110);

		oven.output = new ItemStack(ModItems.COAL_COKE.get(), 64);
		oven.load(ItemStack.EMPTY, SlotState.IDLE, HeatLevel.COLD);
		oven.gas = HeatLevel.COLD;
		oven.update();
		scene.overlay().showText(100)
			.attachKeyFrame()
			.colored(PonderPalette.RED)
			.text("The coal's tar burns off with the gas. To keep it, coke in a Furnace and pump the tar out of its tank")
			.pointAt(chimney)
			.placeNearTarget();
		scene.idle(110);
		scene.markAsFinished();
	}

	public static void basin(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("beehive_oven_basin", "Heating a basin on a Beehive Oven");
		scene.configureBasePlate(0, 0, 5);
		// eight blocks tall: small, and low enough that the mixer clears the title
		scene.scaleSceneView(0.6f);
		scene.setSceneOffsetY(-2.5f);
		Scenery.showPlate(scene, util, "beehive_oven/basin");
		scene.idle(5);

		Oven oven = new Oven(scene, util, util.grid().at(1, 1, 1));
		BlockPos basin = util.grid().at(2, 5, 2);
		BlockPos mixer = util.grid().at(2, 7, 2);
		Selection pillar = util.select().fromTo(4, 1, 2, 4, 5, 2);
		Selection drive = util.select().position(3, 7, 2).add(util.select().position(3, 6, 2))
			.add(util.select().position(4, 6, 2));
		Vec3 firebox = oven.at(BeehiveOven.FIREBOX_MOUTH);
		oven.fuel = new ItemStack(Items.CHARCOAL, 12);
		oven.light(HeatLevel.HOT);
		oven.warm(HeatLevel.HOT, 540);
		oven.basin = BlazeBurnerBlock.HeatLevel.SMOULDERING;
		oven.update();

		scene.world().showSection(oven.whole, Direction.DOWN);
		scene.idle(10);
		scene.world().showSection(util.select().position(basin), Direction.DOWN);
		scene.idle(10);
		scene.world().showSection(pillar, Direction.DOWN);
		scene.idle(8);
		scene.world().showSection(drive.add(util.select().position(mixer)), Direction.DOWN);
		// the cogwheel turns the mixer beside it the other way round
		scene.world().setKineticSpeed(drive, 64);
		scene.world().setKineticSpeed(util.select().position(mixer), -64);
		scene.idle(20);

		scene.overlay().showText(90)
			.attachKeyFrame()
			.text("A basin on an oven's chimney mouth is heated by the fire's hot gas, as hot as the chamber below")
			.pointAt(util.vector().blockSurface(basin, Direction.WEST))
			.placeNearTarget();
		scene.idle(100);

		// melting honey is a heated recipe: the honey block waits in the basin until it is hot enough
		ItemStack honey = new ItemStack(Items.HONEY_BLOCK);
		scene.overlay().showControls(util.vector().topOf(basin), Pointing.RIGHT, 30).withItem(honey);
		scene.idle(10);
		scene.world().createItemOnBeltLike(basin, Direction.UP, honey);
		scene.idle(20);
		scene.overlay().showText(90)
			.attachKeyFrame()
			.colored(PonderPalette.RED)
			.text("Hot only warms it, so heated recipes like melting honey wait")
			.pointAt(util.vector().blockSurface(basin, Direction.WEST))
			.placeNearTarget();
		scene.idle(100);

		scene.overlay().showControls(firebox, Pointing.LEFT, 30).rightClick().withItem(ModItems.COAL_COKE.asStack());
		scene.idle(10);
		oven.fuel = ModItems.COAL_COKE.asStack(8);
		oven.light(HeatLevel.SEARING);
		scene.idle(30);
		oven.warm(HeatLevel.SEARING, 720);
		oven.basin = BlazeBurnerBlock.HeatLevel.KINDLED;
		oven.update();
		scene.idle(10);
		scene.world().modifyBlockEntity(mixer, MechanicalMixerBlockEntity.class,
			MechanicalMixerBlockEntity::startProcessingBasin);
		scene.overlay().showText(90)
			.attachKeyFrame()
			.colored(PonderPalette.GREEN)
			.text("Searing heats it like a fed Blaze Burner. Burn Coal Coke, or fan charcoal with a Bellows at its footing, and give it time")
			.pointAt(util.vector().blockSurface(basin, Direction.WEST))
			.placeNearTarget();
		// at 64 RPM the mixer's head is down from its 20th tick to its 66th; as it rises, the honey block is gone and
		// its honey stays in the basin, which has no spout
		scene.idle(70);
		scene.world().modifyBlockEntityNBT(util.select().position(basin), BasinBlockEntity.class,
			nbt -> nbt.put("InputItems", new ItemStackHandler(9).serializeNBT()));
		ElectrolysisScenes.setBasin(scene, basin, FluidStack.EMPTY,
			new FluidStack(AllFluids.HONEY.get().getSource(), 1000));
		scene.idle(40);

		// with nothing working it, a heated basin boils salt water down
		scene.world().hideSection(drive.add(util.select().position(mixer)), Direction.UP);
		scene.idle(15);
		scene.world().modifyBlockEntityNBT(util.select().position(basin), BasinBlockEntity.class,
			nbt -> nbt.put("OutputItems", new ItemStackHandler(9).serializeNBT()));
		ElectrolysisScenes.setBasin(scene, basin, Chemical.SALT_WATER.stack(1000), FluidStack.EMPTY);
		scene.idle(10);
		scene.overlay().showText(100)
			.attachKeyFrame()
			.text("With nothing working the basin, it boils salt water down to salt instead")
			.pointAt(util.vector().topOf(basin))
			.placeNearTarget();
		scene.effects().emitParticles(util.vector().topOf(basin),
			scene.effects().simpleParticleEmitter(ParticleTypes.CLOUD, new Vec3(0, 0.05, 0)), 0.5f, 100);
		scene.idle(50);
		ElectrolysisScenes.setBasin(scene, basin, Chemical.SALT_WATER.stack(500), FluidStack.EMPTY);
		scene.world().modifyBlockEntityNBT(util.select().position(basin), BasinBlockEntity.class, nbt -> {
			ItemStackHandler output = new ItemStackHandler(9);
			output.setStackInSlot(0, ModItems.SALT.asStack());
			nbt.put("OutputItems", output.serializeNBT());
		});
		scene.idle(60);

		scene.overlay().showControls(util.vector().topOf(basin).add(0, 0.5, 0), Pointing.DOWN, 60)
			.withItem(AllBlocks.FLUID_TANK.asStack());
		scene.overlay().showText(100)
			.attachKeyFrame()
			.text("A steam boiler on its chimney mouth boils at Searing, and only simmers at Hot. A Crucible on its top gets as hot as the chamber")
			.pointAt(util.vector().topOf(basin))
			.placeNearTarget();
		scene.idle(70);
		scene.overlay().showControls(util.vector().topOf(basin).add(0, 0.5, 0), Pointing.DOWN, 40)
			.withItem(ModBlocks.CRUCIBLE.asStack());
		scene.idle(50);
		scene.markAsFinished();
	}

	/**
	 * Hot blast fanning an oven's fire (0.142.0): coke alone brings it to Searing, past which no Bellows fans it; a
	 * stove's hot blast piped into its footing takes it to Blazing on no more fuel. The stove stands built and burning,
	 * as blast_furnace/stove builds it; its fan blows north into its plinth and its fuel gas comes from a tank behind.
	 */
	public static void hotBlast(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("beehive_oven_hot_blast", "Fanning a Beehive Oven with hot blast");
		scene.configureBasePlate(0, 0, 9);
		scene.scaleSceneView(0.6f);
		scene.setSceneOffsetY(-0.5f);
		Scenery.showPlate(scene, util, "beehive_oven/hot_blast");
		scene.idle(5);

		// the oven faced north, its door to the front left, so the pipe joins its west side, to the front right
		Oven oven = new Oven(scene, util, util.grid().at(4, 1, 1), Direction.NORTH);
		Vec3 firebox = oven.at(BeehiveOven.FIREBOX_MOUTH);
		Vec3 walls = util.vector().of(5.5, 3.05, 1.15);
		// the stove faced west from (1, 1, 5), its core at (1, 1, 6); its fan, its gas pump and tank behind it
		Selection stove = util.select().fromTo(1, 1, 5, 2, 7, 6);
		Selection stoveBase = util.select().fromTo(1, 1, 5, 2, 1, 6);
		Selection stoveCore = util.select().position(1, 1, 6);
		Selection supply = util.select().fromTo(1, 1, 7, 2, 2, 8);
		Selection fan = util.select().fromTo(1, 1, 7, 1, 1, 8);
		Selection gasPump = util.select().position(2, 1, 7);
		Selection blast = util.select().fromTo(3, 1, 2, 3, 1, 5);
		Selection blastPump = util.select().position(3, 1, 4);
		Vec3 footing = util.vector().blockSurface(util.grid().at(4, 1, 2), Direction.WEST);

		scene.world().showSection(oven.whole, Direction.DOWN);
		scene.idle(15);
		scene.overlay().showControls(firebox, Pointing.DOWN, 25).rightClick()
			.withItem(ModItems.COAL_COKE.asStack());
		scene.idle(10);
		oven.fuel = ModItems.COAL_COKE.asStack(16);
		oven.light(HeatLevel.SEARING);
		oven.warm(HeatLevel.SEARING, 1150);
		scene.overlay().showText(90)
			.attachKeyFrame()
			.text("Coal Coke burns a Beehive Oven up to Searing, and no Bellows fans it past that")
			.pointAt(firebox)
			.placeNearTarget();
		scene.idle(100);

		scene.world().showSection(stove, Direction.DOWN);
		scene.idle(10);
		scene.world().showSection(supply, Direction.NORTH);
		scene.idle(15);
		scene.world().setKineticSpeed(fan, -64);
		scene.world().setKineticSpeed(gasPump, 32);
		scene.world().modifyBlockEntityNBT(stoveCore, HotBlastStoveBlockEntity.class, nbt -> {
			nbt.putBoolean("Lit", true);
			nbt.putFloat("Bricks", 1250);
			nbt.putInt("Burnt", HotBlastStoveBlockEntity.BURN_RATE);
			nbt.putInt("Blown", HotBlastStoveBlockEntity.BLOW_RATE);
		});
		scene.world().modifyBlocks(stoveBase, s -> s.setValue(HotBlastStoveBlock.LIT, true), false);
		scene.overlay().showText(90)
			.attachKeyFrame()
			.text("A Hot Blast Stove's blast is hotter than any fire's draught: air blown through bricks past 900 °C")
			.pointAt(util.vector().of(0.8, 4, 6))
			.placeNearTarget();
		scene.idle(100);

		scene.world().showSection(blast, Direction.DOWN);
		scene.idle(15);
		scene.world().setKineticSpeed(blastPump, 32);
		oven.hotBlasted = true;
		oven.update();
		scene.idle(10);
		scene.overlay().showText(100)
			.attachKeyFrame()
			.colored(PonderPalette.GREEN)
			.text("Piped into the oven's footing, it fans the fire a level hotter, so coke reaches Blazing")
			.pointAt(footing)
			.placeNearTarget();
		scene.idle(50);
		oven.warm(HeatLevel.BLAZING, 1330);
		scene.idle(60);

		scene.overlay().showControls(walls.add(0, 0.6, 0), Pointing.DOWN, 50).withItem(AllItems.GOGGLES.asStack());
		scene.overlay().showText(100)
			.attachKeyFrame()
			.text("It takes 16 mB a tick and burns no more fuel, where a Bellows burns it twice as fast")
			.pointAt(walls)
			.placeNearTarget();
		scene.idle(110);
		scene.markAsFinished();
	}

	// ---------------------------------------------------------------- the oven in a scene

	/**
	 * An oven in a scene and what its heart holds, rewritten whole each time something changes, as {@link
	 * HeatScenes#setKiln} does for a Furnace. Each change is snapshotted, since the scene plays its instructions later.
	 */
	private static final class Oven {
		final CreateSceneBuilder scene;
		final SceneBuildingUtil util;
		final BlockPos origin;
		final Selection whole, heart;
		final BlockPos firebox;

		final Direction facing;
		HeatLevel heat = HeatLevel.COLD, fuelHeat = HeatLevel.COLD, gas = HeatLevel.COLD;
		float bricks = BeehiveOvenBlockEntity.ROOM;
		boolean lit, fanned, hotBlasted;
		ItemStack fuel = ItemStack.EMPTY, output = ItemStack.EMPTY, piece = ItemStack.EMPTY;
		SlotState state = SlotState.IDLE;
		HeatLevel needed = HeatLevel.COLD;
		BlazeBurnerBlock.HeatLevel basin = BlazeBurnerBlock.HeatLevel.NONE;

		Oven(CreateSceneBuilder scene, SceneBuildingUtil util, BlockPos origin) {
			this(scene, util, origin, FACING);
		}

		Oven(CreateSceneBuilder scene, SceneBuildingUtil util, BlockPos origin, Direction facing) {
			this.scene = scene;
			this.util = util;
			this.origin = origin;
			this.facing = facing;
			this.whole = util.select().fromTo(origin, origin.offset(BeehiveOven.WIDTH - 1, BeehiveOven.HEIGHT - 1,
				BeehiveOven.WIDTH - 1));
			this.heart = util.select().position(origin.offset(BeehiveOven.offset(BeehiveOven.CORE, facing)));
			this.firebox = origin.offset(BeehiveOven.offset(BeehiveOven.FIREBOX, facing));
		}

		/** A point in the oven, in its own pixels as drawn facing north. */
		Vec3 at(double[] point) {
			return BeehiveOven.world(origin, facing, point);
		}

		/** Lit, burning its fuel at {@code burns}. */
		void light(HeatLevel burns) {
			lit = true;
			fuelHeat = burns;
			update();
		}

		/** Its brickwork come to {@code celsius}, which shows as {@code level}. */
		void warm(HeatLevel level, float celsius) {
			heat = level;
			bricks = celsius;
			update();
		}

		/** Every one of its sixteen chamber slots holding {@code each}, in {@code state}, waiting for {@code needs}. */
		void load(ItemStack each, SlotState state, HeatLevel needs) {
			this.piece = each;
			this.state = state;
			this.needed = needs;
			update();
		}

		void update() {
			int slots = BeehiveOvenBlockEntity.CHAMBER_SLOTS;
			ItemStackHandler chamber = new ItemStackHandler(slots);
			int[] states = new int[slots], needs = new int[slots], progress = new int[slots], required = new int[slots];
			for (int i = 0; i < slots; i++) {
				chamber.setStackInSlot(i, piece.copy());
				boolean loaded = !piece.isEmpty();
				states[i] = (loaded ? state : SlotState.IDLE).ordinal();
				needs[i] = (loaded ? needed : HeatLevel.COLD).ordinal();
				// staggered, so the pieces glow one after another as they fire
				progress[i] = loaded && state == SlotState.FIRING ? 20 + i * 4 : 0;
				required[i] = 100;
			}
			ItemStackHandler box = new ItemStackHandler(1);
			box.setStackInSlot(0, fuel.copy());
			ItemStackHandler tray = new ItemStackHandler(BeehiveOvenBlockEntity.TRAY_SLOTS);
			ItemStack done = output.copy();
			for (int i = 0; i < tray.getSlots() && !done.isEmpty(); i++)
				tray.setStackInSlot(i, done.split(done.getMaxStackSize()));

			HeatLevel heat = this.heat, fuelHeat = this.fuelHeat, gas = this.gas;
			float bricks = this.bricks;
			boolean lit = this.lit, fanned = this.fanned, hotBlasted = this.hotBlasted;
			BlazeBurnerBlock.HeatLevel basin = this.basin;
			scene.world().modifyBlocks(whole, s -> s.hasProperty(BeehiveOvenBlock.HEAT)
				? s.setValue(BeehiveOvenBlock.HEAT, heat.ordinal()) : s, false);
			scene.world().modifyBlock(firebox, s -> s.hasProperty(BeehiveOvenBlock.LIT)
				? s.setValue(BeehiveOvenBlock.LIT, lit) : s, false);
			scene.world().modifyBlockEntityNBT(heart, BeehiveOvenBlockEntity.class, nbt -> {
				nbt.put("Chamber", chamber.serializeNBT());
				nbt.put("Firebox", box.serializeNBT());
				nbt.put("Tray", tray.serializeNBT());
				nbt.putIntArray("States", states);
				nbt.putIntArray("Needed", needs);
				nbt.putIntArray("Progress", progress);
				nbt.putIntArray("Required", required);
				nbt.putBoolean("Lit", lit);
				nbt.putInt("BurnTime", lit ? 1000 : 0);
				nbt.putInt("BurnTimeTotal", 1600);
				nbt.putInt("FuelHeat", fuelHeat.ordinal());
				nbt.putInt("Heat", heat.ordinal());
				nbt.putFloat("Bricks", bricks);
				nbt.putFloat("Target", bricks);
				nbt.putInt("Gas", gas.ordinal());
				nbt.putBoolean("Boosted", fanned);
				nbt.putBoolean("HotBlasted", hotBlasted);
				nbt.putInt("BasinHeat", basin.ordinal());
			});
		}
	}
}
