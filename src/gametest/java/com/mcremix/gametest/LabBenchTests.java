package com.mcremix.gametest;

import static com.mcremix.gametest.GT.p;

import java.util.List;

import com.mcremix.McRemix;
import com.mcremix.fluids.Chemical;
import com.mcremix.lab.BenchGlassBlockEntity;
import com.mcremix.lab.CoilCondenserBlock;
import com.mcremix.lab.LabBenchBlock;
import com.mcremix.lab.LabGlass;
import com.mcremix.lab.LabGlassBlock;
import com.mcremix.lab.LabGlassItem;
import com.mcremix.lab.RoundFlaskBlockEntity;
import com.mcremix.registry.ModBlocks;
import com.mcremix.registry.ModItems;
import com.simibubi.create.AllItems;
import com.simibubi.create.foundation.utility.BlockHelper;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * The lab bench (Taran, 2026-11-30): lab glass clicked onto it goes into it, an empty hand or a sneaking wrench lifts the
 * glass back out and leaves the bench, benches stack with only the bottom one on its casing base, and glass broken
 * without Silk Touch gives no glass, its bench staying.
 */
@GameTestHolder(McRemix.ID)
@PrefixGameTestTemplate(false)
public class LabBenchTests {
	/** {@code glass} standing in a lab bench, on the bench's base or not. */
	static BlockState benched(BlockState glass, boolean base) {
		return glass.setValue(LabGlassBlock.BENCH, true).setValue(LabGlassBlock.BASE, base);
	}

	static boolean isBench(GameTestHelper h, BlockPos rel, boolean base) {
		BlockState state = h.getBlockState(rel);
		return state.is(ModBlocks.LAB_BENCH.get()) && state.getValue(LabBenchBlock.BASE) == base;
	}

	/** Whether a source of water stands at {@code rel}. */
	static boolean water(GameTestHelper h, BlockPos rel) {
		return h.getLevel().getFluidState(h.absolutePos(rel)).isSourceOfType(Fluids.WATER);
	}

	/** Whether a source of water stands beside {@code rel}, on any of its four sides. */
	static boolean waterBeside(GameTestHelper h, BlockPos rel) {
		for (Direction side : Direction.Plane.HORIZONTAL)
			if (water(h, rel.relative(side)))
				return true;
		return false;
	}

	/** What dropped around {@code rel}, taken out of the world. */
	static List<ItemStack> droppedAround(GameTestHelper h, BlockPos rel) {
		List<ItemEntity> dropped = h.getLevel().getEntitiesOfClass(ItemEntity.class,
			new AABB(h.absolutePos(rel)).inflate(1.5));
		List<ItemStack> stacks = dropped.stream().map(e -> e.getItem().copy()).toList();
		dropped.forEach(ItemEntity::discard);
		return stacks;
	}

	/**
	 * A bench set on the floor stands on its casing base and one set on it has none; glass clicked onto either goes into
	 * it, and glass in a bench counts as a bench to one above. A coil condenser clicked onto the side of a bench on a
	 * flask stands in it facing down, onto the flask, a reflux flask in benches. With the bench under it mined, the one
	 * above stands on its own base again.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 40)
	public static void benchesStackAndOnlyTheBottomOneKeepsItsBase(GameTestHelper h) {
		BlockPos lower = p(4, 2, 4), upper = lower.above(), top = upper.above();
		TestPlayer player = GT.player(h, p(4, 2, 1));
		GT.click(h, player, lower.below(), Direction.UP, 0.5, ModBlocks.LAB_BENCH.asStack());
		h.assertTrue(isBench(h, lower, true), "a bench set on the floor should stand on its base, is "
			+ h.getBlockState(lower));
		GT.click(h, player, lower, Direction.UP, 0.5, ModBlocks.LAB_BENCH.asStack());
		h.assertTrue(isBench(h, upper, false), "a bench set on a bench should have no base, is " + h.getBlockState(upper));

		GT.click(h, player, upper, Direction.NORTH, 0.5, ModBlocks.ROUND_FLASK.asStack());
		BlockState flask = h.getBlockState(upper);
		h.assertTrue(flask.is(ModBlocks.ROUND_FLASK.get()) && flask.getValue(LabGlassBlock.BENCH)
			&& !flask.getValue(LabGlassBlock.BASE), "a flask clicked onto the upper bench's side should go into it, "
				+ "with no base, is " + flask);
		h.assertTrue(h.getBlockState(upper.north()).isAir(), "the flask should go into the bench, not beside it");
		GT.click(h, player, lower, Direction.NORTH, 0.5, ModBlocks.SETTLING_FLASK.asStack());
		BlockState settling = h.getBlockState(lower);
		h.assertTrue(settling.is(ModBlocks.SETTLING_FLASK.get()) && settling.getValue(LabGlassBlock.BENCH)
			&& settling.getValue(LabGlassBlock.BASE), "a settling flask clicked onto the lower bench should go into it, "
				+ "on its base, is " + settling);
		h.assertFalse(h.getBlockState(upper).getValue(LabGlassBlock.BASE),
			"glass in the bench under it should count as a bench, leaving the upper bench without a base");
		GT.click(h, player, upper, Direction.UP, 0.5, ModBlocks.LAB_BENCH.asStack());
		h.assertTrue(isBench(h, top, false), "a bench set on glass in a bench should have no base, is "
			+ h.getBlockState(top));
		GT.click(h, player, top, Direction.NORTH, 0.5, ModBlocks.COIL_CONDENSER.asStack());
		BlockState condenser = h.getBlockState(top);
		h.assertTrue(condenser.is(ModBlocks.COIL_CONDENSER.get()) && condenser.getValue(LabGlassBlock.BENCH)
			&& condenser.getValue(CoilCondenserBlock.FACING) == Direction.DOWN
			&& condenser.getValue(CoilCondenserBlock.SHAPE) == CoilCondenserBlock.Shape.UPRIGHT,
			"a coil condenser clicked onto the side of the bench on the flask should stand in it, onto the flask, is "
				+ condenser);

		LabCarryTests.lift(h, player, lower);
		h.assertTrue(isBench(h, lower, true), "the settling flask lifted out, its bench should stay on its base");
		List<ItemStack> bench = GT.breakWith(h, lower, new ItemStack(Items.IRON_PICKAXE));
		h.assertTrue(bench.size() == 1 && bench.get(0).is(ModBlocks.LAB_BENCH.get().asItem()),
			"a bench mined with a pickaxe should drop itself, dropped " + bench);
		h.assertTrue(h.getBlockState(upper).getValue(LabGlassBlock.BASE),
			"with the bench under it gone, the flask's bench should stand on its own base");
		h.succeed();
	}

	/**
	 * An empty hand lifts a round flask out of its bench whole, holding its bucket of wood spirit, and leaves the bench;
	 * set back onto the bench, it goes back into it and holds its wood spirit again. A flask on its own lifts out
	 * leaving nothing, a cracked one does not lift, and a sneaking wrench takes a cow receiver out of its bench into the
	 * inventory, its cut and all, leaving the bench.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 40)
	public static void anEmptyHandLiftsGlassOutAndLeavesTheBench(GameTestHelper h) {
		BlockPos benchAt = p(3, 2, 4), aloneAt = p(6, 2, 4), crackedAt = p(9, 2, 4), wrenchedAt = p(12, 2, 4);
		h.setBlock(benchAt, benched(ModBlocks.ROUND_FLASK.getDefaultState(), true));
		((RoundFlaskBlockEntity) h.getBlockEntity(benchAt)).handler().fill(Chemical.WOOD_SPIRIT.stack(1000),
			FluidAction.EXECUTE);
		h.setBlock(aloneAt, ModBlocks.ROUND_FLASK.getDefaultState());
		h.setBlock(crackedAt, benched(ModBlocks.ROUND_FLASK.getDefaultState(), true).setValue(LabGlass.CRACKED, true));
		h.setBlock(wrenchedAt, benched(ModBlocks.COW_RECEIVER.getDefaultState(), true));
		GlassLabTests.cow(h, wrenchedAt).flask(0).fill(Chemical.ACETONE.stack(100), FluidAction.EXECUTE);
		TestPlayer player = GT.player(h, p(7, 2, 1));
		h.runAtTickTime(2, () -> {
			ItemStack lifted = LabCarryTests.lift(h, player, benchAt);
			h.assertTrue(lifted.is(ModBlocks.ROUND_FLASK.get().asItem()) && LabGlassItem.kept(lifted) != null,
				"an empty hand should lift the flask out holding its wood spirit, lifted " + lifted);
			h.assertTrue(isBench(h, benchAt, true), "the flask's bench should stay, on its base, left "
				+ h.getBlockState(benchAt));
			h.assertTrue(droppedAround(h, benchAt).isEmpty() && h.getLevel().getFluidState(h.absolutePos(benchAt.north()))
				.isEmpty(), "lifting a flask out should drop and spill nothing");

			GT.click(h, player, benchAt, Direction.NORTH, 0.5, lifted);
			BlockState back = h.getBlockState(benchAt);
			h.assertTrue(back.is(ModBlocks.ROUND_FLASK.get()) && back.getValue(LabGlassBlock.BENCH),
				"set back onto its bench, the flask should go into it, is " + back);
			RoundFlaskBlockEntity again = (RoundFlaskBlockEntity) h.getBlockEntity(benchAt);
			h.assertTrue(again.input(0).getFluid().isSame(Chemical.WOOD_SPIRIT.fluid()) && again.input(0).getAmount() == 1000,
				"back in its bench, the flask should hold its bucket of wood spirit");
			h.assertTrue(player.getMainHandItem().isEmpty(), "set down, the flask should leave the hand");

			ItemStack alone = LabCarryTests.lift(h, player, aloneAt);
			h.assertTrue(alone.is(ModBlocks.ROUND_FLASK.get().asItem()) && h.getBlockState(aloneAt).isAir(),
				"a flask on its own should lift out whole, leaving nothing, lifted " + alone);
			h.assertTrue(LabCarryTests.lift(h, player, crackedAt).isEmpty()
				&& h.getBlockState(crackedAt).is(ModBlocks.ROUND_FLASK.get()), "a cracked flask should not lift out");

			TestPlayer wrencher = GT.player(h, p(12, 2, 1));
			wrencher.setShiftKeyDown(true);
			GT.click(h, wrencher, wrenchedAt, Direction.NORTH, 0.5, AllItems.WRENCH.asStack());
			wrencher.setShiftKeyDown(false);
			h.assertTrue(isBench(h, wrenchedAt, true), "a sneaking wrench should take the receiver and leave its bench, "
				+ "left " + h.getBlockState(wrenchedAt));
			ItemStack receiver = wrencher.getInventory().items.stream()
				.filter(s -> s.is(ModBlocks.COW_RECEIVER.get().asItem())).findFirst().orElse(ItemStack.EMPTY);
			h.assertTrue(LabGlassItem.kept(receiver) != null && droppedAround(h, wrenchedAt).isEmpty(),
				"the receiver should go into the inventory whole, its cut of acetone inside it");
			h.succeed();
		});
	}

	/**
	 * Broken without Silk Touch, lab glass gives no glass (Taran, 2026-11-30): a flask on its own mined with a pickaxe
	 * drops nothing and spills its water where it stood, and one in a bench broken by hand leaves the bench, its water
	 * running down beside it. Silk Touch takes a flask out of its bench whole, holding its water, and leaves the bench;
	 * a drill breaks a flask in a bench to just the bench's item.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 40)
	public static void glassBrokenWithoutSilkTouchGivesNoGlass(GameTestHelper h) {
		BlockPos aloneAt = p(3, 2, 4), benchAt = p(7, 2, 4), silkAt = p(11, 2, 4), drilledAt = p(3, 2, 9),
			emptyAt = p(7, 2, 9);
		for (BlockPos at : new BlockPos[] { aloneAt, benchAt, silkAt }) {
			h.setBlock(at, at == aloneAt ? ModBlocks.ROUND_FLASK.getDefaultState()
				: benched(ModBlocks.ROUND_FLASK.getDefaultState(), true));
			((RoundFlaskBlockEntity) h.getBlockEntity(at)).handler().fill(new FluidStack(Fluids.WATER, 1000),
				FluidAction.EXECUTE);
		}
		h.setBlock(drilledAt, benched(ModBlocks.ROUND_FLASK.getDefaultState(), true));
		h.setBlock(emptyAt, ModBlocks.GLASS_COLUMN.getDefaultState());
		h.runAtTickTime(2, () -> {
			List<ItemStack> alone = GT.breakWith(h, aloneAt, new ItemStack(Items.IRON_PICKAXE));
			h.assertTrue(alone.isEmpty(), "a flask mined without Silk Touch should drop nothing, dropped " + alone);
			h.assertTrue(water(h, aloneAt), "its bucket of water should spill where it stood");

			List<ItemStack> benched = GT.breakWith(h, benchAt, ItemStack.EMPTY);
			h.assertTrue(benched.isEmpty(), "a flask in a bench broken by hand should drop nothing, dropped " + benched);
			h.assertTrue(isBench(h, benchAt, true), "the flask broken, its bench should stay, left "
				+ h.getBlockState(benchAt));
			h.assertTrue(waterBeside(h, benchAt), "its bucket of water should run down beside the bench");

			ItemStack whole = LabCarryTests.keptPiece(h, GT.breakWith(h, silkAt, LabCarryTests.silkPick()),
				ModBlocks.ROUND_FLASK.asStack(), "a flask in a bench mined with Silk Touch");
			h.assertTrue(whole.getCount() == 1, "Silk Touch should give one flask");
			h.assertTrue(isBench(h, silkAt, true) && !waterBeside(h, silkAt),
				"Silk Touch should take the flask whole and leave its bench, spilling nothing");

			// as a drill breaks it
			BlockHelper.destroyBlock(h.getLevel(), h.absolutePos(drilledAt), 1);
			List<ItemStack> drilled = droppedAround(h, drilledAt);
			h.assertTrue(drilled.size() == 1 && drilled.get(0).is(ModBlocks.LAB_BENCH.get().asItem()),
				"a drill should break a flask in a bench to just the bench, dropped " + drilled);

			List<ItemStack> empty = GT.breakWith(h, emptyAt, ItemStack.EMPTY);
			h.assertTrue(empty.isEmpty() && h.getBlockState(emptyAt).isAir(),
				"an empty glass column broken by hand should drop nothing, dropped " + empty);
			h.succeed();
		});
	}

	/**
	 * A cracked round flask in a bench shatters five seconds on and leaves its bench, its water running down beside it.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 200)
	public static void aCrackedFlaskInABenchShattersAndLeavesTheBench(GameTestHelper h) {
		BlockPos at = p(4, 2, 4);
		h.setBlock(at, benched(ModBlocks.ROUND_FLASK.getDefaultState(), true));
		((RoundFlaskBlockEntity) h.getBlockEntity(at)).handler().fill(new FluidStack(Fluids.WATER, 1000),
			FluidAction.EXECUTE);
		LabGlass.crack(h.getLevel(), h.absolutePos(at), h.getBlockState(at));
		h.succeedWhen(() -> {
			h.assertTrue(isBench(h, at, true), "the cracked flask should shatter and leave its bench, left "
				+ h.getBlockState(at));
			h.assertTrue(waterBeside(h, at), "its bucket of water should run down beside the bench");
			h.assertTrue(droppedAround(h, at).isEmpty(), "a shattered flask should leave no glass");
		});
	}

	/**
	 * In a bench, an empty hand takes a hot tube's copper mesh and what settled in a settling flask before it lifts
	 * either out: a second click lifts the glass, empty of them, and leaves its bench.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 40)
	public static void benchGlassGivesWhatItHoldsBeforeItLifts(GameTestHelper h) {
		BlockPos tubeAt = p(4, 2, 4), settlingAt = p(8, 2, 4);
		h.setBlock(tubeAt, benched(ModBlocks.HOT_TUBE.getDefaultState(), true));
		h.getBlockEntity(tubeAt).getCapability(ForgeCapabilities.ITEM_HANDLER)
			.ifPresent(slots -> slots.insertItem(0, ModItems.COPPER_MESH.asStack(), false));
		h.setBlock(settlingAt, benched(ModBlocks.SETTLING_FLASK.getDefaultState(), true));
		BenchGlassBlockEntity settling = (BenchGlassBlockEntity) h.getBlockEntity(settlingAt);
		// two flakes settled, in its first slot, as a world saved with them would load it
		CompoundTag tag = settling.saveWithoutMetadata();
		CompoundTag flakes = new ItemStack(ModItems.NAPHTHALENE.get(), 2).save(new CompoundTag());
		flakes.putInt("Slot", 0);
		ListTag items = new ListTag();
		items.add(flakes);
		tag.getCompound("Settled").put("Items", items);
		settling.load(tag);
		TestPlayer player = GT.player(h, p(6, 2, 1));
		h.runAtTickTime(2, () -> {
			GT.click(h, player, tubeAt, Direction.NORTH, 0.5, ItemStack.EMPTY);
			h.assertTrue(GT.count(player, ModItems.COPPER_MESH.get()) == 1
				&& h.getBlockState(tubeAt).is(ModBlocks.HOT_TUBE.get()),
				"an empty hand should take the hot tube's copper mesh first, leaving the tube in its bench");
			ItemStack tube = LabCarryTests.lift(h, player, tubeAt);
			h.assertTrue(tube.is(ModBlocks.HOT_TUBE.get().asItem()) && isBench(h, tubeAt, true),
				"a second click should lift the tube out and leave its bench, lifted " + tube);

			GT.click(h, player, settlingAt, Direction.NORTH, 0.5, ItemStack.EMPTY);
			h.assertTrue(GT.count(player, ModItems.NAPHTHALENE.get()) == 2
				&& h.getBlockState(settlingAt).is(ModBlocks.SETTLING_FLASK.get()),
				"an empty hand should take the 2 naphthalene first, leaving the settling flask in its bench");
			ItemStack flask = LabCarryTests.lift(h, player, settlingAt);
			h.assertTrue(flask.is(ModBlocks.SETTLING_FLASK.get().asItem()) && isBench(h, settlingAt, true),
				"a second click should lift the settling flask out and leave its bench, lifted " + flask);
			h.succeed();
		});
	}
}
