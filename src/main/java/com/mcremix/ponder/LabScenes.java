package com.mcremix.ponder;

import com.mcremix.fluids.Chemical;
import com.mcremix.lab.CowReceiverBlock;
import com.mcremix.lab.CowReceiverBlockEntity;
import com.mcremix.lab.FlaskBlockEntity;
import com.mcremix.lab.FlaskItem;
import com.mcremix.lab.HotTubeBlockEntity;
import com.mcremix.lab.LabBenchBlock;
import com.mcremix.lab.LabGlassBlock;
import com.mcremix.lab.RoundFlaskBlockEntity;
import com.mcremix.lab.SeparatingFunnelBlockEntity;
import com.mcremix.lab.SettlingFlaskBlockEntity;
import com.mcremix.lab.StillHeadBlock;
import com.mcremix.registry.ModBlocks;
import com.mcremix.registry.ModItems;
import com.simibubi.create.AllItems;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;

import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.items.ItemStackHandler;

/** Ponder scenes for the glass lab: the still, the glassware beyond it, and the lab benches it all stands in. */
public class LabScenes {

	public static void still(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("lab_still", "Distilling in the glass lab");
		scene.configureBasePlate(0, 0, 5);
		// a bookcase, a brewing stand and a barrel at the back of the bench
		Scenery.showPlate(scene, util, "lab/still");
		scene.idle(5);

		BlockPos fire = util.grid().at(1, 1, 2);
		BlockPos flask = util.grid().at(1, 2, 2);
		BlockPos column = util.grid().at(1, 3, 2);
		BlockPos head = util.grid().at(1, 4, 2);
		BlockPos condenser = util.grid().at(2, 4, 2);
		BlockPos receiver = util.grid().at(2, 3, 2);

		scene.world().showSection(util.select().position(fire), Direction.DOWN);
		scene.idle(10);
		scene.world().showSection(util.select().position(flask), Direction.DOWN);
		scene.idle(15);
		scene.overlay().showText(80)
			.attachKeyFrame()
			.text("A round flask stands on heat like a basin. A campfire's Warm does wash and wood spirit, but coal tar needs a fire's Hot")
			.pointAt(util.vector().blockSurface(flask, Direction.WEST))
			.placeNearTarget();
		scene.idle(90);

		scene.world().showSection(util.select().position(column), Direction.DOWN);
		scene.idle(10);
		scene.world().showSection(util.select().position(head), Direction.DOWN);
		scene.idle(15);
		scene.overlay().showText(80)
			.attachKeyFrame()
			.text("A still head goes on top, with up to three glass column pieces between. Its arm points the way you placed it")
			.pointAt(util.vector().blockSurface(head, Direction.WEST))
			.placeNearTarget();
		scene.idle(90);

		scene.world().showSection(util.select().position(condenser), Direction.WEST);
		scene.idle(10);
		scene.world().showSection(util.select().fromTo(2, 1, 2, 2, 3, 2), Direction.DOWN);
		scene.idle(15);
		scene.overlay().showText(90)
			.attachKeyFrame()
			.text("A coil condenser on the arm, with water piped through, turns vapour back to liquid. A cow receiver under its low end catches the drips")
			.pointAt(util.vector().topOf(condenser))
			.placeNearTarget();
		scene.idle(100);

		setFlask(scene, util, flask, Chemical.WOOD_SPIRIT.stack(1000), FluidStack.EMPTY);
		scene.overlay().showText(90)
			.attachKeyFrame()
			.text("Wood spirit comes over a cut at a time, lightest first: acetone at 56 °C, then methanol at 65 °C")
			.pointAt(util.vector().blockSurface(flask, Direction.WEST))
			.placeNearTarget();
		scene.idle(40);
		setFlask(scene, util, flask, Chemical.WOOD_SPIRIT.stack(900), FluidStack.EMPTY);
		setReceiver(scene, util, receiver, 0, Chemical.ACETONE.stack(100));
		scene.idle(60);

		scene.world().modifyBlock(head, s -> s.setValue(StillHeadBlock.POWERED, true), false);
		scene.world().modifyBlock(receiver, s -> s.setValue(CowReceiverBlock.TURN, 1), false);
		scene.overlay().showText(90)
			.attachKeyFrame()
			.colored(PonderPalette.GREEN)
			.text("As each cut ends, the thermometer climbs and pulses redstone, and the still turns a fresh flask under the drip, so cuts never mix")
			.pointAt(util.vector().topOf(head))
			.placeNearTarget();
		scene.idle(10);
		scene.world().modifyBlock(head, s -> s.setValue(StillHeadBlock.POWERED, false), false);
		scene.idle(40);
		setFlask(scene, util, flask, FluidStack.EMPTY, Chemical.VINEGAR.stack(600));
		setReceiver(scene, util, receiver, 1, Chemical.METHANOL.stack(300));
		scene.idle(50);

		scene.overlay().showControls(util.vector().blockSurface(receiver, Direction.NORTH), Pointing.DOWN, 30)
			.rightClick().withItem(AllItems.WRENCH.asStack());
		scene.overlay().showText(90)
			.attachKeyFrame()
			.text("Turn the receiver yourself with a wrench or a redstone pulse. A bucket takes from the flask you click, sneaking empty-handed tips it out, and pipes draw from them all")
			.pointAt(util.vector().blockSurface(receiver, Direction.NORTH))
			.placeNearTarget();
		scene.idle(100);

		// flask 0, the acetone, stands on the north side now
		scene.overlay().showControls(util.vector().blockSurface(receiver, Direction.NORTH), Pointing.DOWN, 30)
			.rightClick().withItem(ModItems.FLASK.asStack());
		scene.idle(10);
		setReceiver(scene, util, receiver, 0, FluidStack.EMPTY);
		scene.overlay().showText(90)
			.attachKeyFrame()
			.text("A bucket only lifts whole buckets. A flask takes a cut of any size, here 100 mB of acetone, and pours it into any glass, basin or tank")
			.pointAt(util.vector().blockSurface(receiver, Direction.NORTH))
			.placeNearTarget();
		scene.idle(100);

		scene.overlay().showText(90)
			.attachKeyFrame()
			.text("What's left, here vinegar, stays in the round flask. Pipe it off, or sneak with an empty hand to tip it out, before the next batch")
			.pointAt(util.vector().blockSurface(flask, Direction.WEST))
			.placeNearTarget();
		scene.idle(100);

		scene.overlay().showText(80)
			.attachKeyFrame()
			.text("Lift a piece out with an empty hand and it keeps what it holds, mid-batch and all, carrying on wherever you set it down")
			.pointAt(util.vector().blockSurface(flask, Direction.WEST))
			.placeNearTarget();
		scene.idle(90);

		scene.overlay().showText(100)
			.attachKeyFrame()
			.colored(PonderPalette.RED)
			.text("Lab glass takes nothing past Hot, and hot glass cracks in rain or beside water, shattering five seconds later. Put a roof over your lab")
			.pointAt(util.vector().topOf(head))
			.placeNearTarget();
		scene.idle(110);
		scene.markAsFinished();
	}

	public static void bench(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("lab_bench", "Beyond the still");
		scene.configureBasePlate(0, 0, 5);
		Scenery.showPlate(scene, util, "lab/bench");
		scene.idle(5);

		BlockPos tube = util.grid().at(0, 2, 2);
		BlockPos settling = util.grid().at(1, 1, 2);
		BlockPos funnel = util.grid().at(2, 2, 2);
		BlockPos tank = util.grid().at(2, 1, 2);
		BlockPos reflux = util.grid().at(4, 2, 2);

		scene.world().showSection(util.select().fromTo(0, 1, 2, 0, 2, 2), Direction.DOWN);
		scene.idle(15);
		scene.world().modifyBlockEntityNBT(util.select().position(tube), HotTubeBlockEntity.class, nbt -> {
			nbt.put("In0", Chemical.METHANOL.stack(1000).writeToNBT(new CompoundTag()));
			ItemStackHandler catalyst = new ItemStackHandler(1);
			catalyst.setStackInSlot(0, ModItems.COPPER_MESH.asStack());
			nbt.put("Catalyst", catalyst.serializeNBT());
		});
		scene.overlay().showControls(util.vector().topOf(tube), Pointing.DOWN, 30).rightClick()
			.withItem(ModItems.COPPER_MESH.asStack());
		scene.overlay().showText(90)
			.attachKeyFrame()
			.text("A hot tube over a fire does the Steel Furnace's catalyst jobs, up to Hot. Load the catalyst by hand: methanol over copper mesh becomes formaldehyde")
			.pointAt(util.vector().topOf(tube).add(0, -0.25, 0)) // the top of the glass, so the text clears the buttons
			.placeNearTarget();
		scene.idle(50);
		scene.world().modifyBlockEntityNBT(util.select().position(tube), HotTubeBlockEntity.class, nbt -> {
			nbt.put("In0", Chemical.METHANOL.stack(750).writeToNBT(new CompoundTag()));
			nbt.put("Out0", Chemical.FORMALDEHYDE.stack(250).writeToNBT(new CompoundTag()));
		});
		scene.idle(50);

		scene.world().showSection(util.select().position(settling), Direction.DOWN);
		scene.idle(15);
		scene.world().modifyBlockEntityNBT(util.select().position(settling), SettlingFlaskBlockEntity.class, nbt -> {
			nbt.put("Out0", Chemical.STRAINED_CARBOLIC_OIL.stack(250).writeToNBT(new CompoundTag()));
			nbt.put("In0", Chemical.CARBOLIC_OIL.stack(750).writeToNBT(new CompoundTag()));
			ItemStackHandler settled = new ItemStackHandler(SettlingFlaskBlockEntity.SLOTS);
			settled.setStackInSlot(0, new ItemStack(ModItems.NAPHTHALENE.get(), 2));
			nbt.put("Settled", settled.serializeNBT());
		});
		scene.overlay().showText(90)
			.attachKeyFrame()
			.text("A settling flask, kept off the heat, lets things settle: carbolic oil grows naphthalene for a hand or funnel to take, and the strained oil pipes off")
			.pointAt(util.vector().blockSurface(settling, Direction.WEST))
			.placeNearTarget();
		scene.idle(100);

		scene.world().showSection(util.select().position(tank), Direction.DOWN);
		scene.idle(10);
		scene.world().showSection(util.select().position(funnel), Direction.DOWN);
		scene.idle(15);
		scene.world().modifyBlockEntityNBT(util.select().position(funnel), SeparatingFunnelBlockEntity.class, nbt -> {
			nbt.put("Out0", Chemical.SODIUM_PHENOLATE.stack(500).writeToNBT(new CompoundTag()));
			nbt.put("Out1", Chemical.CREOSOTE.stack(500).writeToNBT(new CompoundTag()));
		});
		scene.overlay().showText(100)
			.attachKeyFrame()
			.text("A separating funnel shakes two liquids into layers, here sodium phenolate under creosote. The heavy layer drains from the bottom tap, the light one from the top or sides")
			.pointAt(util.vector().blockSurface(funnel, Direction.WEST))
			.placeNearTarget();
		scene.idle(110);

		scene.world().showSection(util.select().fromTo(4, 1, 2, 4, 3, 2), Direction.DOWN);
		scene.idle(15);
		scene.world().modifyBlockEntityNBT(util.select().position(reflux), RoundFlaskBlockEntity.class, nbt -> {
			nbt.put("In0", Chemical.ETHYLENE_DICHLORIDE.stack(250).writeToNBT(new CompoundTag()));
			nbt.put("In1", Chemical.CAUSTIC_SODA.stack(250).writeToNBT(new CompoundTag()));
		});
		scene.overlay().showText(100)
			.attachKeyFrame()
			.text("A round flask with a coil condenser on top is a reflux flask: it cooks Create's heated fluid-only mixes a bucket at a time over a fire, losing nothing")
			.pointAt(util.vector().blockSurface(reflux, Direction.EAST))
			.placeNearTarget();
		scene.idle(60);
		scene.world().modifyBlockEntityNBT(util.select().position(reflux), RoundFlaskBlockEntity.class, nbt -> {
			nbt.put("In0", new CompoundTag());
			nbt.put("In1", new CompoundTag());
			nbt.put("Out0", Chemical.ETHYLENE_GLYCOL.stack(250).writeToNBT(new CompoundTag()));
			nbt.put("Out1", Chemical.SALT_WATER.stack(250).writeToNBT(new CompoundTag()));
		});
		scene.idle(50);
		scene.markAsFinished();
	}

	public static void benches(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("lab_benches", "Lab benches");
		scene.configureBasePlate(0, 0, 5);
		Scenery.showPlate(scene, util, "lab/benches");
		scene.idle(5);

		BlockPos lower = util.grid().at(2, 1, 2);
		BlockPos upper = util.grid().at(2, 2, 2);

		scene.world().showSection(util.select().position(lower), Direction.DOWN);
		scene.idle(15);
		scene.overlay().showControls(util.vector().topOf(lower), Pointing.DOWN, 30).rightClick()
			.withItem(ModBlocks.ROUND_FLASK.asStack());
		scene.idle(10);
		scene.world().setBlock(lower, ModBlocks.ROUND_FLASK.getDefaultState().setValue(LabGlassBlock.BENCH, true),
			false);
		scene.overlay().showText(80)
			.attachKeyFrame()
			.text("Click lab glass onto a lab bench and it stands in it, clamped to the rod")
			.pointAt(util.vector().blockSurface(lower, Direction.WEST))
			.placeNearTarget();
		scene.idle(90);

		scene.world().showSection(util.select().position(upper), Direction.DOWN);
		scene.idle(15);
		scene.overlay().showControls(util.vector().topOf(upper), Pointing.DOWN, 30).rightClick()
			.withItem(ModBlocks.GLASS_COLUMN.asStack());
		scene.idle(10);
		scene.world().setBlock(upper, ModBlocks.GLASS_COLUMN.getDefaultState().setValue(LabGlassBlock.BENCH, true)
			.setValue(LabGlassBlock.BASE, false), false);
		scene.overlay().showText(80)
			.attachKeyFrame()
			.text("Benches stack, and only the bottom one keeps its casing base")
			.pointAt(util.vector().blockSurface(upper, Direction.WEST))
			.placeNearTarget();
		scene.idle(90);

		setFlask(scene, util, lower, Chemical.WOOD_SPIRIT.stack(1000), FluidStack.EMPTY);
		scene.idle(10);
		scene.overlay().showControls(util.vector().blockSurface(lower, Direction.WEST), Pointing.LEFT, 30)
			.rightClick();
		scene.idle(10);
		scene.world().setBlock(lower, ModBlocks.LAB_BENCH.getDefaultState(), false);
		scene.overlay().showText(90)
			.attachKeyFrame()
			.text("An empty hand lifts a piece back out, contents and all, and leaves the bench")
			.pointAt(util.vector().blockSurface(lower, Direction.WEST))
			.placeNearTarget();
		scene.idle(100);

		scene.overlay().showControls(util.vector().blockSurface(upper, Direction.WEST), Pointing.LEFT, 30)
			.leftClick().withItem(new ItemStack(Items.IRON_PICKAXE));
		scene.idle(10);
		scene.world().destroyBlock(upper);
		scene.world().setBlock(upper, ModBlocks.LAB_BENCH.getDefaultState().setValue(LabBenchBlock.BASE, false),
			false);
		scene.overlay().showText(90)
			.attachKeyFrame()
			.colored(PonderPalette.RED)
			.text("Mined without Silk Touch, glass shatters and leaves only its bench. Lift it out instead")
			.pointAt(util.vector().blockSurface(upper, Direction.WEST))
			.placeNearTarget();
		scene.idle(100);

		FluidStack spirit = Chemical.WOOD_SPIRIT.stack(600);
		scene.overlay().showControls(util.vector().blockSurface(lower, Direction.WEST), Pointing.LEFT, 30)
			.rightClick().withItem(FlaskItem.of(spirit));
		scene.idle(10);
		scene.world().setBlock(lower, ModBlocks.FLASK.getDefaultState().setValue(LabGlassBlock.BENCH, true), false);
		scene.world().modifyBlockEntityNBT(util.select().position(lower), FlaskBlockEntity.class,
			nbt -> nbt.put("In0", spirit.writeToNBT(new CompoundTag())));
		scene.overlay().showText(80)
			.attachKeyFrame()
			.text("A flask goes in too, liquid and all")
			.pointAt(util.vector().blockSurface(lower, Direction.WEST))
			.placeNearTarget();
		scene.idle(90);

		BlockPos hung = util.grid().at(3, 2, 2);
		BlockPos further = util.grid().at(4, 2, 2);
		scene.overlay().showControls(util.vector().topOf(hung), Pointing.DOWN, 30).rightClick()
			.withItem(ModBlocks.LAB_BENCH.asStack());
		scene.idle(10);
		scene.world().showSection(util.select().position(hung), Direction.WEST);
		scene.idle(15);
		scene.world().showSection(util.select().position(further), Direction.WEST);
		scene.idle(5);
		scene.overlay().showText(90)
			.attachKeyFrame()
			.text("Click a bench onto another's side and it hangs off it, no base needed")
			.pointAt(util.vector().blockSurface(hung, Direction.NORTH))
			.placeNearTarget();
		scene.idle(100);

		scene.overlay().showControls(util.vector().blockSurface(upper, Direction.WEST), Pointing.LEFT, 30)
			.leftClick().withItem(new ItemStack(Items.IRON_PICKAXE));
		scene.idle(10);
		scene.world().destroyBlock(upper);
		scene.idle(2);
		scene.world().destroyBlock(hung);
		scene.idle(2);
		scene.world().destroyBlock(further);
		scene.overlay().showText(90)
			.attachKeyFrame()
			.colored(PonderPalette.RED)
			.text("Knock out what holds them up and down they come, like scaffolding")
			.pointAt(util.vector().blockSurface(upper, Direction.WEST))
			.placeNearTarget();
		scene.idle(100);
		scene.markAsFinished();
	}

	private static void setFlask(CreateSceneBuilder scene, SceneBuildingUtil util, BlockPos flask, FluidStack in,
		FluidStack out) {
		scene.world().modifyBlockEntityNBT(util.select().position(flask), RoundFlaskBlockEntity.class, nbt -> {
			nbt.put("In0", in.writeToNBT(new CompoundTag()));
			nbt.put("Out0", out.writeToNBT(new CompoundTag()));
		});
	}

	private static void setReceiver(CreateSceneBuilder scene, SceneBuildingUtil util, BlockPos receiver, int i,
		FluidStack held) {
		scene.world().modifyBlockEntityNBT(util.select().position(receiver), CowReceiverBlockEntity.class,
			nbt -> nbt.put("Flask" + i, held.writeToNBT(new CompoundTag())));
	}
}
