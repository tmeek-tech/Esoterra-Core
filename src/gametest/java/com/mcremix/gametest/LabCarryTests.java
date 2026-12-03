package com.mcremix.gametest;

import static com.mcremix.gametest.GT.p;

import java.util.List;

import com.mcremix.McRemix;
import com.mcremix.fluids.Chemical;
import com.mcremix.fluids.MoltenMetal;
import com.mcremix.formula.Formulas;
import com.mcremix.lab.BenchGlassBlockEntity;
import com.mcremix.lab.CoilCondenserBlockEntity;
import com.mcremix.lab.CowReceiverBlock;
import com.mcremix.lab.CowReceiverBlockEntity;
import com.mcremix.lab.FlaskItem;
import com.mcremix.lab.HotTubeBlockEntity;
import com.mcremix.lab.LabGlass;
import com.mcremix.lab.LabGlassItem;
import com.mcremix.lab.RoundFlaskBlockEntity;
import com.mcremix.registry.ModBlocks;
import com.mcremix.registry.ModFluids;
import com.mcremix.registry.ModItems;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.fluids.transfer.GenericItemEmptying;
import com.simibubi.create.content.fluids.transfer.GenericItemFilling;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.fluid.SmartFluidTankBehaviour;
import com.simibubi.create.foundation.fluid.SmartFluidTank;
import com.simibubi.create.foundation.utility.BlockHelper;

import net.createmod.catnip.data.Pair;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Lab glass carried with what it holds (Taran, 2026-11-30): a piece lifted out with an empty hand, picked up with a
 * wrench or mined with Silk Touch keeps its liquids, its catalyst or what settled, and its batch, in its item, which no
 * longer stacks, and carries on where it is set down, with nothing loose dropped beside it; a cracked piece still goes
 * to nothing. The flask carries part-buckets: it takes a cow receiver's
 * cut whole, pours what fits into glass or a basin before taking, and Create's spouts and drains fill and empty it one
 * at a time; it holds no gas and nothing past Hot, and sneaking tips it out.
 */
@GameTestHolder(McRemix.ID)
@PrefixGameTestTemplate(false)
public class LabCarryTests {
	/** The one stack {@code drops} should be: an item of {@code piece}, keeping what it held. */
	static ItemStack keptPiece(GameTestHelper h, List<ItemStack> drops, ItemStack piece, String what) {
		h.assertTrue(drops.size() == 1 && drops.get(0).is(piece.getItem()),
			what + " taken whole should come away as just itself, came away as " + drops);
		ItemStack drop = drops.get(0);
		h.assertTrue(LabGlassItem.kept(drop) != null, what + " should keep what it held in its item");
		h.assertTrue(drop.getMaxStackSize() == 1, what + " holding something should not stack");
		h.assertFalse(LabGlassItem.describe(LabGlassItem.kept(drop)).isEmpty(),
			what + "'s item should list what it holds");
		return drop;
	}

	static int water(IFluidHandler tanks) {
		int total = 0;
		for (int i = 0; i < tanks.getTanks(); i++)
			if (tanks.getFluidInTank(i).getFluid().isSame(Fluids.WATER))
				total += tanks.getFluidInTank(i).getAmount();
		return total;
	}

	/** A pickaxe with Silk Touch, which mines lab glass whole. */
	static ItemStack silkPick() {
		ItemStack pick = new ItemStack(Items.IRON_PICKAXE);
		pick.enchant(Enchantments.SILK_TOUCH, 1);
		return pick;
	}

	/** Lifts the piece at {@code rel} out with {@code player}'s empty hand, and returns what came up into the hand. */
	static ItemStack lift(GameTestHelper h, TestPlayer player, BlockPos rel) {
		GT.click(h, player, rel, Direction.NORTH, 0.5, ItemStack.EMPTY);
		ItemStack lifted = player.getMainHandItem().copy();
		player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
		return lifted;
	}

	/** Sets {@code stack} down on top of the block at {@code under}, as a player does. */
	static void setDown(GameTestHelper h, TestPlayer player, BlockPos under, ItemStack stack) {
		GT.click(h, player, under, Direction.UP, 0.5, stack);
	}

	/**
	 * A round flask holding wood spirit and vinegar, mined with Silk Touch, drops itself with both inside and nothing
	 * spilled, and set down again holds them; an empty one drops a plain item that stacks with new ones.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 40)
	public static void aRoundFlaskMinedWholeKeepsWhatItHolds(GameTestHelper h) {
		BlockPos full = p(4, 2, 4), empty = p(10, 2, 4), back = p(4, 2, 8);
		h.setBlock(full, ModBlocks.ROUND_FLASK.getDefaultState());
		RoundFlaskBlockEntity flask = (RoundFlaskBlockEntity) h.getBlockEntity(full);
		GlassLabTests.saved(flask, "Out0", Chemical.VINEGAR.stack(600));
		flask.handler().fill(Chemical.WOOD_SPIRIT.stack(1000), FluidAction.EXECUTE);
		h.setBlock(empty, ModBlocks.ROUND_FLASK.getDefaultState());
		TestPlayer player = GT.player(h, p(4, 2, 11));
		h.runAtTickTime(2, () -> {
			ItemStack drop = keptPiece(h, GT.breakWith(h, full, silkPick()), ModBlocks.ROUND_FLASK.asStack(),
				"a filled round flask");
			h.assertTrue(h.getBlockState(full).isAir(), "a flask mined whole should spill nothing, left "
				+ h.getBlockState(full));
			List<ItemStack> plain = GT.breakWith(h, empty, silkPick());
			h.assertTrue(plain.size() == 1 && ItemStack.isSameItemSameTags(plain.get(0), ModBlocks.ROUND_FLASK.asStack()),
				"an empty flask should drop a plain one that stacks with new ones, dropped " + plain);

			setDown(h, player, back.below(), drop);
			h.assertTrue(h.getBlockEntity(back) instanceof RoundFlaskBlockEntity, "the flask should set down again");
			RoundFlaskBlockEntity again = (RoundFlaskBlockEntity) h.getBlockEntity(back);
			h.assertTrue(again.input(0).getFluid().isSame(Chemical.WOOD_SPIRIT.fluid()) && again.input(0).getAmount() == 1000
				&& again.output(0).getFluid().isSame(Chemical.VINEGAR.fluid()) && again.output(0).getAmount() == 600,
				"set down, the flask should hold its bucket of wood spirit and 600 mB of vinegar, holds " + again.contents()
					.stream().map(f -> f.getAmount() + " mB of " + f.getDisplayName().getString()).toList());
			h.succeed();
		});
	}

	/**
	 * A round flask lifted out by hand part-way through distilling a bucket of wood spirit and set straight back down
	 * carries on with its batch, and the bucket still comes over as a whole one does, nothing lost and nothing twice.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 900)
	public static void aStillPickedUpMidBatchCarriesOn(GameTestHelper h) {
		BlockPos flaskAt = p(4, 3, 4), receiver = GlassLabTests.receiverOf(flaskAt, 2);
		RoundFlaskBlockEntity still = GlassLabTests.still(h, flaskAt, 2);
		still.handler().fill(Chemical.WOOD_SPIRIT.stack(1000), FluidAction.EXECUTE);
		TestPlayer player = GT.player(h, p(4, 2, 1));
		boolean[] moved = { false };
		h.onEachTick(() -> {
			if (moved[0] || GlassLabTests.cow(h, receiver).flask(0).isEmpty())
				return;
			moved[0] = true;
			ItemStack drop = keptPiece(h, List.of(lift(h, player, flaskAt)), ModBlocks.ROUND_FLASK.asStack(),
				"a round flask mid-batch");
			h.assertTrue(h.getBlockState(flaskAt).isAir(), "a flask on its own should leave nothing where it stood");
			h.assertTrue(LabGlassItem.kept(drop).contains("Batch"), "a flask mid-batch should keep its batch");
			setDown(h, player, flaskAt.below(), drop);
			h.assertTrue(h.getBlockEntity(flaskAt) instanceof RoundFlaskBlockEntity,
				"the flask should set down again on its campfire");
		});
		h.succeedWhen(() -> {
			h.assertTrue(moved[0], "the flask should have been picked up once the first cut came over");
			GlassLabTests.assertWoodSpiritCut(h, (RoundFlaskBlockEntity) h.getBlockEntity(flaskAt),
				GlassLabTests.cow(h, receiver), 1000);
		});
	}

	/**
	 * A hot tube mined with Silk Touch keeps its catalyst, and a settling flask picked up with a wrench what settled, with
	 * nothing dropped loose; set down, they hold them again. Broken by a drill, a settling flask shatters, leaving what
	 * settled in it loose, as a cracked one does.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 40)
	public static void benchGlassKeepsItsCatalystAndWhatSettled(GameTestHelper h) {
		BlockPos tubeAt = p(3, 2, 4), settlingAt = p(7, 2, 4), crackedAt = p(10, 2, 4), wrenchedAt = p(13, 2, 4);
		h.setBlock(tubeAt, ModBlocks.HOT_TUBE.getDefaultState());
		GlassLabTests.fluids(h.getBlockEntity(tubeAt), Direction.NORTH).fill(Chemical.METHANOL.stack(250),
			FluidAction.EXECUTE);
		HotTubeBlockEntity tube = (HotTubeBlockEntity) h.getBlockEntity(tubeAt);
		tube.getCapability(net.minecraftforge.common.capabilities.ForgeCapabilities.ITEM_HANDLER)
			.ifPresent(slots -> slots.insertItem(0, ModItems.COPPER_MESH.asStack(), false));
		for (BlockPos at : new BlockPos[] { settlingAt, crackedAt, wrenchedAt }) {
			h.setBlock(at, ModBlocks.SETTLING_FLASK.getDefaultState());
			BenchGlassBlockEntity flask = (BenchGlassBlockEntity) h.getBlockEntity(at);
			GlassLabTests.saved(flask, "Out0", Chemical.STRAINED_CARBOLIC_OIL.stack(250));
			// two flakes settled, in its first slot, as a world saved with them would load it
			CompoundTag tag = flask.saveWithoutMetadata();
			CompoundTag flakes = new ItemStack(ModItems.NAPHTHALENE.get(), 2).save(new CompoundTag());
			flakes.putInt("Slot", 0);
			ListTag items = new ListTag();
			items.add(flakes);
			tag.getCompound("Settled").put("Items", items);
			flask.load(tag);
		}
		h.setBlock(crackedAt, h.getBlockState(crackedAt).setValue(LabGlass.CRACKED, true));
		TestPlayer player = GT.player(h, p(7, 2, 11));
		h.runAtTickTime(2, () -> {
			ItemStack tubeItem = keptPiece(h, GT.breakWith(h, tubeAt, silkPick()), ModBlocks.HOT_TUBE.asStack(),
				"a hot tube with its catalyst");

			// as a drill breaks it
			AABB around = new AABB(h.absolutePos(settlingAt)).inflate(1.5);
			BlockHelper.destroyBlock(h.getLevel(), h.absolutePos(settlingAt), 1);
			List<ItemEntity> dropped = h.getLevel().getEntitiesOfClass(ItemEntity.class, around);
			List<ItemStack> drilled = dropped.stream().map(e -> e.getItem().copy()).toList();
			h.assertTrue(drilled.size() == 1 && drilled.get(0).is(ModItems.NAPHTHALENE.get())
				&& drilled.get(0).getCount() == 2, "a settling flask broken by a drill should shatter, leaving just its 2 "
					+ "naphthalene, left " + drilled);
			dropped.forEach(ItemEntity::discard);

			List<ItemStack> shards = GT.breakWith(h, crackedAt, ItemStack.EMPTY);
			h.assertTrue(shards.size() == 1 && shards.get(0).is(ModItems.NAPHTHALENE.get())
				&& shards.get(0).getCount() == 2, "a cracked settling flask should leave just its 2 naphthalene, left "
					+ shards);

			// picked up sneaking with a wrench, into the inventory
			TestPlayer wrencher = GT.player(h, p(13, 2, 1));
			wrencher.setShiftKeyDown(true);
			GT.click(h, wrencher, wrenchedAt, Direction.NORTH, 0.5, AllItems.WRENCH.asStack());
			ItemStack wrenched = wrencher.getInventory().items.stream()
				.filter(s -> s.is(ModBlocks.SETTLING_FLASK.get().asItem())).findFirst().orElse(ItemStack.EMPTY);
			h.assertTrue(LabGlassItem.kept(wrenched) != null && GT.count(wrencher, ModItems.NAPHTHALENE.get()) == 0
				&& h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(h.absolutePos(wrenchedAt)).inflate(1.5))
					.isEmpty(), "a wrench should pick a settling flask up whole, what settled inside it");

			setDown(h, player, p(3, 1, 8), tubeItem);
			setDown(h, player, p(7, 1, 8), wrenched);
			HotTubeBlockEntity tubeAgain = (HotTubeBlockEntity) h.getBlockEntity(p(3, 2, 8));
			h.assertTrue(tubeAgain.catalyst().is(ModItems.COPPER_MESH.get())
				&& tubeAgain.input(0).getFluid().isSame(Chemical.METHANOL.fluid()) && tubeAgain.input(0).getAmount() == 250,
				"set down, the hot tube should hold its copper mesh and 250 mB of methanol");
			BenchGlassBlockEntity settlingAgain = (BenchGlassBlockEntity) h.getBlockEntity(p(7, 2, 8));
			int flakes = settlingAgain.items().stream().filter(s -> s.is(ModItems.NAPHTHALENE.get()))
				.mapToInt(ItemStack::getCount).sum();
			h.assertTrue(flakes == 2 && settlingAgain.output(0).getAmount() == 250,
				"set down, the settling flask should hold its 2 naphthalene and its strained oil, holds " + flakes);
			h.succeed();
		});
	}

	/**
	 * Lifted out by hand, a cow receiver keeps its four flasks, its vent and which flask was under the drip, and a coil
	 * condenser its water and warm water.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 40)
	public static void aCowReceiverKeepsItsFlasksAndItsTurn(GameTestHelper h) {
		BlockPos receiverAt = p(4, 2, 4), condenserAt = p(9, 2, 4);
		h.setBlock(receiverAt, ModBlocks.COW_RECEIVER.getDefaultState().setValue(CowReceiverBlock.TURN, 2));
		CowReceiverBlockEntity receiver = GlassLabTests.cow(h, receiverAt);
		receiver.flask(0).fill(Chemical.ACETONE.stack(100), FluidAction.EXECUTE);
		receiver.flask(1).fill(Chemical.METHANOL.stack(300), FluidAction.EXECUTE);
		h.setBlock(condenserAt, ModBlocks.COIL_CONDENSER.getDefaultState());
		CoilCondenserBlockEntity condenser = (CoilCondenserBlockEntity) h.getBlockEntity(condenserAt);
		condenser.tanks().feed.fill(new FluidStack(Fluids.WATER, 700), FluidAction.EXECUTE);
		GlassLabTests.saved(condenser, "Output", Chemical.WARM_WATER.stack(300));
		TestPlayer player = GT.player(h, p(6, 2, 11));
		h.runAtTickTime(2, () -> {
			ItemStack receiverItem = keptPiece(h, List.of(lift(h, player, receiverAt)), ModBlocks.COW_RECEIVER.asStack(),
				"a cow receiver with cuts in it");
			ItemStack condenserItem = keptPiece(h, List.of(lift(h, player, condenserAt)),
				ModBlocks.COIL_CONDENSER.asStack(), "a coil condenser with water in it");
			setDown(h, player, p(4, 1, 8), receiverItem);
			setDown(h, player, p(9, 1, 8), condenserItem);
			CowReceiverBlockEntity again = GlassLabTests.cow(h, p(4, 2, 8));
			h.assertTrue(again.current() == 2, "set down, the receiver should still be turned to its third flask, it is on "
				+ again.current());
			h.assertTrue(again.flask(0).getFluidAmount() == 100 && again.flask(1).getFluidAmount() == 300
				&& again.flask(1).getFluid().getFluid().isSame(Chemical.METHANOL.fluid()),
				"set down, the receiver's flasks should hold their cuts");
			CoilCondenserBlockEntity condenserAgain = (CoilCondenserBlockEntity) h.getBlockEntity(p(9, 2, 8));
			h.assertTrue(condenserAgain.tanks().feed.getFluidAmount() == 700
				&& condenserAgain.tanks().output.getFluidAmount() == 300,
				"set down, the condenser should hold its water and warm water");
			h.succeed();
		});
	}

	/**
	 * An empty flask, one of a stack, takes a 300 mB cut whole from the receiver's flask on the side clicked, leaving the
	 * rest of the stack empty; it pours the cut into a round flask and is a plain empty flask again, stacking with the rest.
	 * Holding something it is named for it, does not stack, and shows its liquid's formula.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 40)
	public static void aFlaskTakesACutWholeAndPoursItOut(GameTestHelper h) {
		BlockPos receiverAt = p(4, 2, 4), flaskAt = p(9, 2, 4);
		h.setBlock(receiverAt, ModBlocks.COW_RECEIVER.getDefaultState());
		CowReceiverBlockEntity receiver = GlassLabTests.cow(h, receiverAt);
		// its front, north, is flask 0, and the rest go clockwise
		receiver.flask(0).fill(Chemical.ACETONE.stack(100), FluidAction.EXECUTE);
		receiver.flask(1).fill(Chemical.METHANOL.stack(300), FluidAction.EXECUTE);
		h.setBlock(flaskAt, ModBlocks.ROUND_FLASK.getDefaultState());
		TestPlayer player = GT.player(h, p(6, 2, 2));
		h.runAtTickTime(2, () -> {
			GT.click(h, player, receiverAt, Direction.EAST, 0.5, new ItemStack(ModItems.FLASK.get(), 2));
			h.assertTrue(receiver.flask(1).isEmpty() && receiver.flask(0).getFluidAmount() == 100,
				"a flask on the receiver's east side should take just the east flask's cut");
			h.assertTrue(player.getMainHandItem().is(ModItems.FLASK.get()) && player.getMainHandItem().getCount() == 1
				&& FlaskItem.contents(player.getMainHandItem()).isEmpty(), "one of the two flasks should stay empty in hand");
			ItemStack cut = player.getInventory().items.stream().filter(s -> !FlaskItem.contents(s).isEmpty())
				.findFirst().orElse(ItemStack.EMPTY);
			FluidStack held = FlaskItem.contents(cut);
			h.assertTrue(held.getFluid().isSame(Chemical.METHANOL.fluid()) && held.getAmount() == 300,
				"the other should hold the whole 300 mB cut of methanol, holds " + held.getAmount());
			h.assertTrue(cut.getMaxStackSize() == 1, "a flask holding something should not stack");
			h.assertTrue(GlassLabTests.says(cut.getHoverName(), "item.esoterra_core.flask.filled"),
				"a flask holding something should be named for it, is " + cut.getHoverName().getString());
			Formulas.Index formulas = Formulas.Index.of(FormulaTests.formulas().values());
			h.assertTrue(formulas.of(cut) != null && formulas.of(cut) == formulas.of(Chemical.METHANOL.fluid())
				&& formulas.of(ModItems.FLASK.asStack()) == null,
				"a flask should show its liquid's formula, and an empty one none");

			int slot = player.getInventory().items.indexOf(cut);
			player.getInventory().setItem(slot, ItemStack.EMPTY);
			ItemStack spare = player.getMainHandItem().copy();
			GT.click(h, player, flaskAt, Direction.NORTH, 0.5, cut);
			RoundFlaskBlockEntity flask = (RoundFlaskBlockEntity) h.getBlockEntity(flaskAt);
			h.assertTrue(flask.input(0).getFluid().isSame(Chemical.METHANOL.fluid()) && flask.input(0).getAmount() == 300,
				"the flask should pour its 300 mB of methanol into the round flask");
			h.assertTrue(ItemStack.isSameItemSameTags(player.getMainHandItem(), spare),
				"poured out, it should be a plain empty flask again, stacking with the other");
			h.succeed();
		});
	}

	/**
	 * A flask pours what fits before it takes: 500 mB of water into a basin with room for 400 pours 400, keeping 100,
	 * and then, the basin full, takes up to its fill. An item drain, which pipes fill nothing, still empties it as it
	 * does a bucket, rather than the flask drinking from it.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 40)
	public static void aFlaskPoursWhatFitsBeforeItTakes(GameTestHelper h) {
		BlockPos basinAt = p(4, 2, 4), drainAt = p(9, 2, 4);
		h.setBlock(basinAt, AllBlocks.BASIN.getDefaultState());
		IFluidHandler basin = GlassLabTests.fluids(h.getBlockEntity(basinAt), Direction.UP);
		basin.fill(new FluidStack(Fluids.WATER, 600), FluidAction.EXECUTE);
		h.setBlock(drainAt, AllBlocks.ITEM_DRAIN.getDefaultState());
		SmartFluidTank drain = BlockEntityBehaviour.get(h.getBlockEntity(drainAt), SmartFluidTankBehaviour.TYPE)
			.getPrimaryHandler();
		drain.fill(new FluidStack(Fluids.WATER, 500), FluidAction.EXECUTE);
		TestPlayer player = GT.player(h, p(6, 2, 2));
		h.runAtTickTime(2, () -> {
			GT.click(h, player, basinAt, Direction.UP, 0.5, FlaskItem.of(new FluidStack(Fluids.WATER, 500)));
			FluidStack left = FlaskItem.contents(player.getMainHandItem());
			h.assertTrue(water(basin) == 1000 && left.getAmount() == 100,
				"a flask of 500 mB should pour the 400 that fit into the basin and keep 100, keeps " + left.getAmount()
					+ " and the basin holds " + water(basin));
			GT.click(h, player, basinAt, Direction.UP, 0.5, player.getMainHandItem());
			left = FlaskItem.contents(player.getMainHandItem());
			h.assertTrue(left.getAmount() == 1000 && water(basin) == 100,
				"with no room in the basin, the flask should fill up from it, holds " + left.getAmount());

			// on its side, where a pipe would draw from it
			GT.click(h, player, drainAt, Direction.NORTH, 0.5, FlaskItem.of(new FluidStack(Fluids.WATER, 300)));
			h.assertTrue(FlaskItem.contents(player.getMainHandItem()).isEmpty() && drain.getFluidAmount() == 800,
				"an item drain holding water should empty a flask of water, not fill it, holds "
					+ FlaskItem.contents(player.getMainHandItem()).getAmount() + " and the drain " + drain.getFluidAmount());
			h.succeed();
		});
	}

	/**
	 * Create's spout fills one flask of a stack at a time, and its item drain empties one; a flask takes no gas and
	 * nothing past Hot, nor a second liquid; sneaking with it tips it out; and it is a glass bottle stoppered with a
	 * button.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 40)
	public static void flasksFillByCreateAndTakeOnlyWhatLabGlassDoes(GameTestHelper h) {
		ItemStack stack = new ItemStack(ModItems.FLASK.get(), 3);
		FluidStack ethanol = Chemical.ETHANOL.stack(1000);
		h.assertTrue(GenericItemFilling.canItemBeFilled(h.getLevel(), stack)
			&& GenericItemFilling.getRequiredAmountForItem(h.getLevel(), stack, ethanol) == 1000,
			"a spout should see an empty flask takes a bucket");
		ItemStack filled = GenericItemFilling.fillItem(h.getLevel(), 1000, stack, ethanol);
		h.assertTrue(stack.getCount() == 2 && FlaskItem.contents(stack).isEmpty()
			&& FlaskItem.contents(filled).getAmount() == 1000 && filled.getCount() == 1,
			"a spout should fill one flask of three, leaving two empty");
		Pair<FluidStack, ItemStack> drained = GenericItemEmptying.emptyItem(h.getLevel(), filled, false);
		h.assertTrue(drained.getFirst().getAmount() == 1000 && FlaskItem.contents(drained.getSecond()).isEmpty(),
			"an item drain should empty it");

		h.assertFalse(FlaskItem.takes(Chemical.CARBON_DIOXIDE.stack(100)), "a flask should hold no gas");
		h.assertFalse(FlaskItem.takes(new FluidStack(ModFluids.molten(MoltenMetal.COPPER).source().get(), 100)),
			"a flask should hold nothing past Hot, as molten copper is");
		ItemStack water = FlaskItem.of(new FluidStack(Fluids.WATER, 400));
		IFluidHandler handler = water.getCapability(
			net.minecraftforge.common.capabilities.ForgeCapabilities.FLUID_HANDLER_ITEM).orElseThrow(IllegalStateException::new);
		h.assertTrue(handler.fill(Chemical.ETHANOL.stack(100), FluidAction.EXECUTE) == 0
			&& handler.fill(Chemical.CARBON_DIOXIDE.stack(100), FluidAction.EXECUTE) == 0
			&& handler.fill(new FluidStack(Fluids.WATER, 900), FluidAction.EXECUTE) == 600,
			"a flask of water should take only water, up to a bucket");

		TestPlayer player = GT.player(h, p(4, 2, 4));
		player.setShiftKeyDown(true);
		player.setItemInHand(InteractionHand.MAIN_HAND, FlaskItem.of(Chemical.ACETONE.stack(100)));
		player.gameMode.useItem(player, h.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND);
		h.assertTrue(FlaskItem.contents(player.getMainHandItem()).isEmpty(), "sneaking should tip a flask out");

		ItemStack made = GT.craftInInventory(h, Items.GLASS_BOTTLE, Items.OAK_BUTTON);
		h.assertTrue(made.is(ModItems.FLASK.get()), "a glass bottle and a button should make a flask, made " + made);
		h.succeed();
	}
}
