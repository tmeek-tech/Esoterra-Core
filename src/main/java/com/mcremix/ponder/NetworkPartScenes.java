package com.mcremix.ponder;

import static com.mcremix.ponder.EnergisticsScenes.stack;
import static com.mcremix.ponder.NetworkScenes.join;
import static com.mcremix.ponder.NetworkScenes.look;
import static com.mcremix.ponder.NetworkScenes.power;
import static com.mcremix.ponder.NetworkScenes.say;
import static com.mcremix.ponder.NetworkScenes.set;

import com.mcremix.energistics.Energistics;
import com.simibubi.create.AllItems;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;

import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.element.ElementLink;
import net.createmod.ponder.api.element.EntityElement;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

/**
 * Ponder scenes for what goes on and into the cables of Applied Energistics' networks (0.166.0): what keeps cables apart, what
 * watches, picks up and puts down for a network, and how one hands things to machines. The builds are
 * tools/gen_energistics_ponder.py's.
 */
public class NetworkPartScenes {
	/** Lines of cable side by side, one of them cut off by its Toggle Bus and then lit through a Quartz Fiber. */
	public static void cables(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("me_cables", "Keeping cables apart");
		scene.configureBasePlate(0, 0, 6);
		scene.scaleSceneView(0.9f);
		Scenery.showPlate(scene, util, "energistics/cables");
		scene.idle(5);

		Selection lines = util.select().fromTo(2, 1, 1, 5, 1, 3), fourth = util.select().fromTo(2, 1, 4, 5, 1, 4);
		Selection across = util.select().fromTo(1, 1, 1, 1, 1, 4), ends = util.select().fromTo(2, 1, 1, 2, 1, 4);
		Selection cutOff = util.select().fromTo(3, 1, 1, 5, 1, 1), lender = util.select().position(4, 1, 2);
		BlockPos bus = util.grid().at(3, 1, 1), lever = util.grid().at(3, 1, 0);
		join(scene, ends, Direction.WEST, false);
		// the fiber comes later
		scene.world().modifyBlockEntityNBT(lender, BlockEntity.class, nbt -> nbt.remove("north"), true);
		join(scene, util.select().position(4, 1, 1), Direction.SOUTH, false);
		for (int z = 3; z >= 1; z--) {
			scene.world().showSection(util.select().fromTo(2, 1, z, 5, 1, z), Direction.DOWN);
			scene.idle(5);
		}
		scene.idle(10);
		say(scene, 90)
			.text("Cables of two colours never join, so networks can run side by side. There are 32 colours to dye them")
			.pointAt(util.vector().centerOf(3, 1, 2));
		scene.idle(100);

		scene.world().showSection(across, Direction.EAST);
		join(scene, ends, Direction.WEST, true);
		scene.idle(15);
		say(scene, 70)
			.text("Plain Fluix Cable joins every colour")
			.pointAt(util.vector().centerOf(1, 1, 2));
		scene.idle(80);

		scene.world().showSection(fourth, Direction.NORTH);
		scene.idle(15);
		say(scene, 90)
			.text("Cable Anchors keep even two of one colour apart. They make a ladder of a cable, too")
			.pointAt(util.vector().centerOf(3, 1, 3).add(0, 0, 0.5));
		scene.idle(100);

		scene.world().showSection(util.select().position(lever), Direction.DOWN);
		scene.idle(15);
		scene.world().modifyBlock(lever, state -> state.setValue(LeverBlock.POWERED, false), false);
		scene.effects().indicateRedstone(lever);
		look(scene, util.select().position(bus), visual -> {
			if (visual.contains("on"))
				visual.putBoolean("on", false);
		});
		power(scene, cutOff, false);
		scene.idle(10);
		say(scene, 90)
			.text("A Toggle Bus is a cable with a switch in it: it joins only while it has a redstone signal")
			.pointAt(util.vector().centerOf(bus).add(-0.3, 0, 0));
		scene.idle(100);

		scene.world().restoreBlocks(lender);
		join(scene, util.select().position(4, 1, 1), Direction.SOUTH, true);
		scene.idle(5);
		power(scene, cutOff, true);
		scene.idle(5);
		say(scene, 100)
			.text("Quartz Fiber lends one network another's power, and nothing else: they still can't see what the other holds")
			.pointAt(util.vector().of(4.5, 1.6, 2));
		scene.idle(110);

		ItemStack facade = stack("facade", 1);
		facade.getOrCreateTag().putString("item", "create:industrial_iron_block");
		CompoundTag saved = facade.save(new CompoundTag());
		for (int x = 5; x >= 2; x--) {
			for (int z = 3; z <= 4; z++)
				scene.world().modifyBlockEntityNBT(util.select().position(x, 1, z), BlockEntity.class,
					nbt -> nbt.put("facadeUp", saved.copy()), true);
			scene.idle(4);
		}
		scene.idle(5);
		say(scene, 100)
			.colored(PonderPalette.GREEN)
			.text("A facade hides cable behind the face of almost any full block. Set one in the middle of four Cable Anchors to make some")
			.pointAt(util.vector().topOf(3, 1, 4));
		scene.idle(110);
		scene.markAsFinished();
	}

	/** A Millstone that stops once there's flour enough: the scene lets the clutch in and out. */
	public static void emitter(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("level_emitter", "Making just enough");
		scene.configureBasePlate(0, 0, 5);
		Scenery.showPlate(scene, util, "energistics/emitter");
		scene.idle(5);

		BlockPos millstone = util.grid().at(2, 1, 2), cog = util.grid().at(2, 1, 3), clutch = cog.above();
		BlockPos emitter = util.grid().at(3, 2, 3);
		Selection driven = util.select().position(cog), mill = util.select().position(millstone);
		scene.world().showSection(util.select().fromTo(millstone, cog.above(2)), Direction.DOWN);
		scene.world().setKineticSpeed(util.select().fromTo(cog, cog.above(2)), 32);
		scene.world().setKineticSpeed(mill, -32);
		scene.idle(10);
		scene.world().showSection(util.select().fromTo(3, 1, 2, 3, 2, 3), Direction.WEST);
		scene.idle(15);
		scene.overlay().showControls(util.vector().topOf(emitter), Pointing.DOWN, 60).rightClick()
			.withItem(AllItems.WHEAT_FLOUR.asStack());
		say(scene, 100)
			.text("A Level Emitter watches how much there is of one thing, and gives a redstone signal above the amount you set, or below it")
			.pointAt(util.vector().blockSurface(emitter, Direction.NORTH).add(-0.3, 0, 0.2));
		scene.idle(110);

		scene.world().modifyBlock(clutch, state -> state.setValue(BlockStateProperties.POWERED, true), false);
		scene.world().setKineticSpeed(driven.add(mill), 0);
		on(scene, util.select().position(emitter), true);
		scene.effects().indicateRedstone(clutch);
		scene.idle(10);
		say(scene, 90)
			.colored(PonderPalette.GREEN)
			.text("Against a clutch, it stops the Millstone once there's flour enough, and starts it again when you bake")
			.pointAt(util.vector().blockSurface(millstone, Direction.NORTH));
		scene.idle(100);
		say(scene, 80)
			.text("It takes up no channel, so every machine can have one")
			.pointAt(util.vector().blockSurface(emitter, Direction.NORTH).add(-0.3, 0, 0.2));
		scene.idle(90);
		scene.world().modifyBlock(clutch, state -> state.setValue(BlockStateProperties.POWERED, false), false);
		scene.world().setKineticSpeed(driven, 32);
		scene.world().setKineticSpeed(mill, -32);
		on(scene, util.select().position(emitter), false);
		scene.overlay().showControls(util.vector().topOf(emitter), Pointing.DOWN, 90).rightClick()
			.withItem(stack("crafting_card", 1));
		say(scene, 100)
			.text("With a Crafting Card in it, it answers to orders instead: it gives its signal only while somebody wants the thing made")
			.pointAt(util.vector().blockSurface(emitter, Direction.NORTH).add(-0.3, 0, 0.2));
		scene.idle(110);
		scene.markAsFinished();
	}

	/** Lights the lamp of an emitter or a switch, or puts it out. */
	private static void on(CreateSceneBuilder scene, Selection part, boolean on) {
		look(scene, part, visual -> {
			if (visual.contains("on"))
				visual.putBoolean("on", on);
		});
	}

	public static void planes(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("me_planes", "Breaking and placing blocks");
		scene.configureBasePlate(0, 0, 5);
		Scenery.showPlate(scene, util, "energistics/planes");
		scene.idle(5);

		BlockPos cluster = util.grid().at(2, 1, 3), placed = util.grid().at(2, 1, 1);
		Selection bud = util.select().position(cluster);
		Vec3 breaker = util.vector().of(3, 1.5, 3.5), setter = util.vector().of(3, 1.5, 1.5);
		scene.world().showSection(util.select().fromTo(3, 1, 3, 4, 1, 3), Direction.DOWN);
		scene.idle(5);
		scene.world().showSection(util.select().fromTo(cluster, cluster.south()), Direction.DOWN);
		scene.idle(15);
		say(scene, 100)
			.text("An Annihilation Plane breaks the block in front of it, or picks up what falls there, and puts it straight in the network")
			.pointAt(breaker);
		scene.idle(25);
		for (String size : new String[] { "small_quartz_bud", "medium_quartz_bud", "large_quartz_bud", "quartz_cluster" }) {
			if (size.equals("small_quartz_bud"))
				scene.world().destroyBlock(cluster);
			scene.idle(15);
			scene.world().setBlock(cluster, Energistics.block(size).defaultBlockState()
				.setValue(BlockStateProperties.FACING, Direction.NORTH), true);
		}
		scene.idle(25);
		ItemStack lucky = stack("annihilation_plane", 1);
		lucky.enchant(Enchantments.BLOCK_FORTUNE, 3);
		scene.overlay().showControls(util.vector().topOf(3, 1, 3), Pointing.DOWN, 90).withItem(lucky);
		scene.world().destroyBlock(cluster);
		say(scene, 100)
			.text("It takes a pickaxe's enchantments: with Fortune it gets more from each cluster, with Silk Touch the cluster itself")
			.pointAt(breaker);
		scene.idle(110);
		say(scene, 90)
			.text("It breaks only what the network has room for. To make it choosy, limit what the cells will take")
			.pointAt(util.vector().blockSurface(util.grid().at(4, 1, 3), Direction.NORTH));
		scene.idle(100);

		scene.world().showSection(util.select().fromTo(3, 1, 1, 4, 1, 2), Direction.DOWN);
		scene.idle(15);
		scene.world().showSection(util.select().position(placed), Direction.WEST);
		scene.idle(10);
		say(scene, 110)
			.colored(PonderPalette.GREEN)
			.text("A Formation Plane does the opposite: whatever its network is given, it sets down as a block, or drops. This one lays the vault's bricks")
			.pointAt(setter);
		for (int i = 0; i < 2; i++) {
			scene.idle(35);
			scene.world().destroyBlock(placed);
			scene.idle(15);
			scene.world().setBlock(placed, Blocks.BRICKS.defaultBlockState(), false);
		}
		scene.idle(20);
		scene.markAsFinished();
	}

	public static void interfaces(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("me_interface", "Handing things over");
		scene.configureBasePlate(0, 0, 6);
		scene.scaleSceneView(0.9f);
		Scenery.showPlate(scene, util, "energistics/interfaces");
		scene.idle(5);

		BlockPos face = util.grid().at(3, 1, 4), funnel = util.grid().at(3, 1, 3), from = util.grid().at(5, 1, 1);
		BlockPos to = util.grid().at(2, 1, 1);
		Selection other = util.select().fromTo(0, 1, 4, 2, 1, 4);
		Vec3 top = util.vector().topOf(face);
		scene.world().showSection(util.select().fromTo(3, 1, 4, 5, 1, 4), Direction.DOWN);
		scene.idle(10);
		scene.world().showSection(util.select().position(funnel), Direction.SOUTH);
		scene.idle(10);
		ItemStack iron = new ItemStack(Items.IRON_INGOT);
		scene.overlay().showControls(top, Pointing.DOWN, 60).rightClick().withItem(iron);
		say(scene, 110)
			.text("Ask an ME Interface for up to nine things, and it keeps that much of each on hand for funnels, hoppers and pipes")
			.pointAt(util.vector().blockSurface(face, Direction.NORTH));
		for (int i = 0; i < 4; i++) {
			scene.idle(25);
			ElementLink<EntityElement> out = scene.world().createItemEntity(util.vector().centerOf(funnel).add(0, -0.1, -0.4),
				util.vector().of(0, 0, -0.03), iron);
			scene.world().flapFunnel(funnel, true);
			scene.idle(2);
			if (i < 3)
				scene.world().modifyEntity(out, entity -> entity.setNoGravity(false));
		}
		scene.idle(12);
		scene.world().modifyEntities(ItemEntity.class, Entity::discard);
		say(scene, 80)
			.text("Anything else put into one goes to the network's storage")
			.pointAt(top);
		scene.idle(90);

		scene.world().showSection(other, Direction.EAST);
		scene.idle(15);
		say(scene, 110)
			.text("Ask it for nothing, and a Storage Bus of another network's sees all this one holds through it, and can take from it")
			.pointAt(util.vector().centerOf(2, 1, 4));
		scene.idle(120);

		scene.world().showSection(util.select().fromTo(3, 1, 1, 4, 1, 1).add(util.select().fromTo(4, 1, 2, 4, 1, 3)),
			Direction.DOWN);
		scene.world().showSection(util.select().position(from).add(util.select().position(to)), Direction.DOWN);
		scene.idle(15);
		say(scene, 110)
			.colored(PonderPalette.GREEN)
			.text("An Import Bus and a Storage Bus alone on a network make a pipe: there's nowhere else for things to go. Quartz Fiber powers it")
			.pointAt(util.vector().centerOf(to));
		scene.idle(120);
		scene.markAsFinished();
	}

	/** One provider filling a Furnace top and side, through an interface on a network of its own. */
	public static void patterns(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("me_patterns", "Patterns for any machine");
		scene.configureBasePlate(0, 0, 6);
		scene.scaleSceneView(0.9f);
		Scenery.showPlate(scene, util, "energistics/patterns");
		scene.idle(5);

		BlockPos provider = util.grid().at(3, 1, 3), face = provider.above(), furnace = util.grid().at(2, 2, 3);
		BlockPos hopper = furnace.below(), terminal = util.grid().at(4, 1, 3);
		scene.world().showSection(util.select().fromTo(terminal, terminal.east()), Direction.DOWN);
		scene.idle(5);
		scene.world().showSection(util.select().position(provider), Direction.DOWN);
		scene.idle(15);
		scene.overlay().showControls(util.vector().blockSurface(terminal, Direction.NORTH), Pointing.RIGHT, 80).rightClick()
			.withItem(stack("processing_pattern", 1));
		say(scene, 120)
			.text("Crafting patterns are for the crafting table. For any other machine write a processing pattern: what goes in and what should come back. The network takes your word for it")
			.pointAt(util.vector().blockSurface(terminal, Direction.NORTH));
		scene.idle(130);

		scene.overlay().showControls(util.vector().topOf(provider), Pointing.DOWN, 60).rightClick()
			.withItem(stack("certus_quartz_wrench", 1));
		scene.idle(20);
		scene.world().modifyBlock(provider, state -> set(state, "push_direction", "up"), false);
		say(scene, 100)
			.text("A Pattern Provider hands all of it at once to whatever it touches. Use a wrench on it and it pushes one way only")
			.pointAt(util.vector().blockSurface(provider, Direction.NORTH));
		scene.idle(110);

		scene.world().showSection(util.select().fromTo(1, 1, 3, 2, 1, 3), Direction.DOWN);
		scene.idle(5);
		scene.world().showSection(util.select().position(furnace), Direction.DOWN);
		scene.idle(5);
		scene.world().showSection(util.select().fromTo(face, face.east()), Direction.DOWN);
		scene.idle(5);
		scene.world().showSection(util.select().fromTo(1, 3, 3, 3, 3, 3).add(util.select().position(1, 2, 3)), Direction.DOWN);
		scene.idle(15);
		say(scene, 120)
			.text("Pushed into an Interface on a small network of its own, the parts go where its Storage Buses let them: ore in at the top, fuel at the side")
			.pointAt(util.vector().blockSurface(face, Direction.NORTH));
		scene.idle(30);
		scene.world().modifyBlock(furnace, state -> state.hasProperty(BlockStateProperties.LIT)
			? state.setValue(BlockStateProperties.LIT, true) : state, false);
		scene.idle(100);
		say(scene, 90)
			.text("The hopper takes what's done back to the provider. That's how the network knows the order is filled")
			.pointAt(util.vector().blockSurface(hopper, Direction.NORTH));
		scene.idle(100);
		say(scene, 120)
			.colored(PonderPalette.GREEN)
			.text("Blocking Mode holds the next batch until the machine has eaten the last. And two providers with the same pattern share the work between two machines")
			.pointAt(util.vector().blockSurface(provider, Direction.NORTH));
		scene.idle(130);
		scene.markAsFinished();
	}
}
