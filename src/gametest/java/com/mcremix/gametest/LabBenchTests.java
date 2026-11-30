package com.mcremix.gametest;

import static com.mcremix.gametest.GT.p;

import java.util.List;

import com.mcremix.McRemix;
import com.mcremix.fluids.Chemical;
import com.mcremix.fluids.MoltenMetal;
import com.mcremix.lab.BenchGlassBlockEntity;
import com.mcremix.lab.BenchSupport;
import com.mcremix.lab.BenchSupport.Hang;
import com.mcremix.lab.CoilCondenserBlock;
import com.mcremix.lab.FlaskBlockEntity;
import com.mcremix.lab.FlaskItem;
import com.mcremix.lab.LabBenchBlock;
import com.mcremix.lab.LabGlass;
import com.mcremix.lab.LabGlassBlock;
import com.mcremix.lab.LabGlassItem;
import com.mcremix.lab.RoundFlaskBlockEntity;
import com.mcremix.lab.StillHeadBlock;
import com.mcremix.registry.ModBlocks;
import com.mcremix.registry.ModFluids;
import com.mcremix.registry.ModItems;
import com.simibubi.create.AllItems;
import com.simibubi.create.foundation.utility.BlockHelper;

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
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * The lab bench (Taran, 2026-11-30): lab glass clicked onto it goes into it, an empty hand or a sneaking wrench lifts the
 * glass back out and leaves the bench, benches stack with only the bottom one on its casing base, one with nothing under
 * it hangs from a bench beside it, benches nothing holds up come down as scaffolding does, and glass broken without
 * Silk Touch gives no glass, its bench staying.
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

	/**
	 * Whether a bench at {@code rel}, empty or holding glass, hangs from the bench beside it, as {@code hang} says, with
	 * no base.
	 */
	static boolean hangs(GameTestHelper h, BlockPos rel, Hang hang) {
		BlockState state = h.getBlockState(rel);
		return LabBenchBlock.isBench(state) && !state.getValue(LabBenchBlock.BASE)
			&& state.getValue(LabBenchBlock.HANG) == hang;
	}

	/** Sets a lab bench down on top of, or beside, the block at {@code rel}, as a player does. */
	static void benchOnto(GameTestHelper h, TestPlayer player, BlockPos rel, Direction face) {
		GT.click(h, player, rel, face, 0.5, ModBlocks.LAB_BENCH.asStack());
	}

	/** The items lying in the box from {@code from} to {@code to}, without taking them away. */
	static List<ItemStack> lyingIn(GameTestHelper h, BlockPos from, BlockPos to) {
		AABB box = new AABB(h.absolutePos(from), h.absolutePos(to).offset(1, 1, 1));
		return h.getLevel().getEntitiesOfClass(ItemEntity.class, box).stream().map(e -> e.getItem().copy()).toList();
	}

	/** How many lab benches lie among {@code items}. */
	static int benchItems(List<ItemStack> items) {
		return items.stream().filter(i -> i.is(ModBlocks.LAB_BENCH.get().asItem())).mapToInt(ItemStack::getCount).sum();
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
	 * flask stands in it facing down, onto the flask, a reflux flask in benches. With the bench under them mined, the
	 * benches above come down, as scaffolding does, their glass breaking as it does without Silk Touch.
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
		h.succeedWhen(() -> {
			h.assertTrue(h.getBlockState(upper).isAir() && h.getBlockState(top).isAir(),
				"with the bench under them gone, the flask's and condenser's benches should come down, left "
					+ h.getBlockState(upper) + " and " + h.getBlockState(top));
			List<ItemStack> fell = lyingIn(h, lower.offset(-2, -1, -2), top.offset(2, 1, 2));
			h.assertTrue(benchItems(fell) == 2 && fell.stream().noneMatch(i -> i.is(ModBlocks.ROUND_FLASK.get().asItem())
				|| i.is(ModBlocks.COIL_CONDENSER.get().asItem())),
				"the two benches should drop as benches and their glass break to nothing, dropped " + fell);
		});
	}

	/**
	 * A bench set beside a bench with nothing under it hangs from it (Taran, 2026-11-30: "make a bench placed on the
	 * side of another bench connect horizontally and not have a base"), and one beside that from it, out to six, as far
	 * as scaffolding reaches, and no further. One set beside a bench on the floor stands on its own base, one set on a
	 * hanging bench is stacked on it, and glass clicked onto a hanging bench goes into it, the bench still hanging. In mid
	 * air with no bench beside it, a bench is not set down at all. A liquid holds no bench up; a campfire does.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 40)
	public static void aBenchBesideABenchHangsFromIt(GameTestHelper h) {
		BlockPos lower = p(2, 2, 8), upper = lower.above();
		TestPlayer player = GT.player(h, p(2, 2, 1));
		benchOnto(h, player, lower.below(), Direction.UP);
		benchOnto(h, player, lower, Direction.UP);
		h.assertTrue(isBench(h, lower, true) && isBench(h, upper, false)
			&& h.getBlockState(upper).getValue(LabBenchBlock.HANG) == Hang.NONE,
			"a bench on the floor should stand on its base and one on it be stacked, are " + h.getBlockState(lower)
				+ " and " + h.getBlockState(upper));
		for (int out = 1; out <= BenchSupport.REACH; out++) {
			BlockPos at = upper.east(out);
			benchOnto(h, player, at.west(), Direction.EAST);
			h.assertTrue(hangs(h, at, Hang.WEST), "a bench " + out + " out beside the stacked one should hang from the "
				+ "bench west of it with no base, is " + h.getBlockState(at));
		}
		BlockPos tooFar = upper.east(BenchSupport.REACH + 1);
		benchOnto(h, player, tooFar.west(), Direction.EAST);
		h.assertTrue(h.getBlockState(tooFar).isAir(), "a bench seven out should not be set down, as scaffolding "
			+ "reaches no further, found " + h.getBlockState(tooFar));

		BlockPos beside = lower.north();
		benchOnto(h, player, lower, Direction.NORTH);
		h.assertTrue(isBench(h, beside, true) && h.getBlockState(beside).getValue(LabBenchBlock.HANG) == Hang.NONE,
			"a bench beside one on the floor should stand on its own base, is " + h.getBlockState(beside));
		BlockPos stacked = upper.east(2).above();
		benchOnto(h, player, upper.east(2), Direction.UP);
		h.assertTrue(isBench(h, stacked, false) && h.getBlockState(stacked).getValue(LabBenchBlock.HANG) == Hang.NONE,
			"a bench on a hanging bench should be stacked on it, is " + h.getBlockState(stacked));
		GT.click(h, player, upper.east(), Direction.NORTH, 0.5, ModBlocks.ROUND_FLASK.asStack());
		BlockState flask = h.getBlockState(upper.east());
		h.assertTrue(flask.is(ModBlocks.ROUND_FLASK.get()) && flask.getValue(LabGlassBlock.BENCH)
			&& !flask.getValue(LabGlassBlock.BASE) && flask.getValue(LabGlassBlock.HANG) == Hang.WEST,
			"a flask clicked onto a hanging bench should go into it, the bench still hanging, is " + flask);

		BlockPos pillar = p(12, 3, 3), alone = pillar.west();
		h.setBlock(pillar.below(), Blocks.STONE);
		h.setBlock(pillar, Blocks.STONE);
		benchOnto(h, player, pillar, Direction.WEST);
		h.assertTrue(h.getBlockState(alone).isAir(), "a bench in mid air with no bench beside it should not be set "
			+ "down, found " + h.getBlockState(alone));

		BlockPos overWater = p(13, 3, 12), overFire = p(10, 2, 12);
		h.setBlock(overWater.below(), Blocks.WATER);
		h.setBlock(overFire.below(), Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, true));
		BenchSupport.Support water = BenchSupport.of(h.getLevel(), h.absolutePos(overWater));
		BenchSupport.Support fire = BenchSupport.of(h.getLevel(), h.absolutePos(overFire));
		h.assertTrue(!water.held() && fire.held() && fire.base(), "a liquid should hold no bench up and a campfire "
			+ "should, on its base: water " + water + ", campfire " + fire);

		// turned or mirrored, as a contraption or structure turns it, its bar turns with it
		BlockState hanging = h.getBlockState(upper.east(3));
		BlockState head = ModBlocks.STILL_HEAD.getDefaultState().setValue(StillHeadBlock.FACING, Direction.EAST)
			.setValue(LabGlassBlock.BENCH, true).setValue(LabGlassBlock.BASE, false)
			.setValue(LabGlassBlock.HANG, Hang.WEST);
		BlockState turned = head.rotate(Rotation.CLOCKWISE_90), mirrored = head.mirror(Mirror.FRONT_BACK);
		h.assertTrue(hanging.rotate(Rotation.CLOCKWISE_90).getValue(LabBenchBlock.HANG) == Hang.NORTH
			&& hanging.mirror(Mirror.FRONT_BACK).getValue(LabBenchBlock.HANG) == Hang.EAST
			&& turned.getValue(LabGlassBlock.HANG) == Hang.NORTH && turned.getValue(StillHeadBlock.FACING) == Direction.SOUTH
			&& mirrored.getValue(LabGlassBlock.HANG) == Hang.EAST
			&& mirrored.getValue(StillHeadBlock.FACING) == Direction.WEST,
			"a hanging bench turned a quarter or mirrored should hang the way turned, and glass in one turn too: "
				+ hanging.rotate(Rotation.CLOCKWISE_90) + ", " + hanging.mirror(Mirror.FRONT_BACK) + ", " + turned
				+ ", " + mirrored);
		h.succeed();
	}

	/**
	 * Mined from under them, a stack of benches and what hangs from it come down a bench at a time, as scaffolding
	 * does (Taran, 2026-11-30: "The whole thing should come down like scaffolding if its support is broken"): a round
	 * flask of water in the stacked bench, a hand flask in the bench hanging from it, a bench stacked on that and one
	 * hanging further out all go, each bench dropping as a bench and the glass breaking to nothing, its water spilling.
	 * A bench on the floor beside them stays.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 60)
	public static void benchesComeDownLikeScaffolding(GameTestHelper h) {
		BlockPos lower = p(3, 2, 4), upper = lower.above(), hung = upper.east(), onHung = hung.above(),
			further = hung.east(), apart = lower.west(2);
		TestPlayer player = GT.player(h, p(3, 2, 1));
		benchOnto(h, player, lower.below(), Direction.UP);
		benchOnto(h, player, lower, Direction.UP);
		GT.click(h, player, upper, Direction.NORTH, 0.5, ModBlocks.ROUND_FLASK.asStack());
		((RoundFlaskBlockEntity) h.getBlockEntity(upper)).handler().fill(new FluidStack(Fluids.WATER, 1000),
			FluidAction.EXECUTE);
		benchOnto(h, player, upper, Direction.EAST);
		GT.click(h, player, hung, Direction.NORTH, 0.5, FlaskItem.of(new FluidStack(Fluids.WATER, 600)));
		benchOnto(h, player, hung, Direction.UP);
		benchOnto(h, player, hung, Direction.EAST);
		benchOnto(h, player, apart.below(), Direction.UP);
		BlockState flask = h.getBlockState(hung);
		h.assertTrue(flask.is(ModBlocks.FLASK.get()) && flask.getValue(LabGlassBlock.HANG) == Hang.WEST
			&& isBench(h, onHung, false) && hangs(h, further, Hang.WEST) && isBench(h, apart, true),
			"the benches should be set up hanging and stacked, are " + flask + ", " + h.getBlockState(onHung) + ", "
				+ h.getBlockState(further) + " and " + h.getBlockState(apart));

		List<ItemStack> mined = GT.breakWith(h, lower, new ItemStack(Items.IRON_PICKAXE));
		h.assertTrue(benchItems(mined) == 1, "the bench mined should drop itself, dropped " + mined);
		h.succeedWhen(() -> {
			for (BlockPos at : List.of(upper, hung, onHung, further))
				h.assertTrue(!LabBenchBlock.isBench(h.getBlockState(at)), "with nothing holding it up, the bench at " + at
					+ " should come down, is " + h.getBlockState(at));
			h.assertTrue(isBench(h, apart, true), "the bench on the floor beside them should stay");
			List<ItemStack> fell = lyingIn(h, p(0, 1, 1), p(9, 6, 8));
			h.assertTrue(benchItems(fell) == 4 && fell.stream().noneMatch(i -> i.is(ModBlocks.ROUND_FLASK.get()
				.asItem()) || i.is(ModItems.FLASK.get())), "the four benches should drop as benches and their glass "
					+ "break to nothing, dropped " + fell);
			boolean spilt = false;
			for (BlockPos at : BlockPos.betweenClosed(p(1, 2, 2), p(6, 4, 6)))
				spilt |= water(h, at);
			h.assertTrue(spilt, "the round flask's bucket of water should spill");
		});
	}

	/**
	 * A bench hanging between two stacks keeps to the one it hangs from when the second comes alongside, and when a flask
	 * goes into it; with the bottom of its stack mined, it hangs from the other and that stack's upper bench from it in
	 * turn, and nothing comes down; with the other stack's bottom mined too, nothing holds the three up and they come
	 * down, the flask breaking to nothing.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 60)
	public static void aBenchHeldTwoWaysStaysWhenOneGoes(GameTestHelper h) {
		BlockPos left = p(3, 2, 10), leftTop = left.above(), middle = leftTop.east(), right = p(5, 2, 10),
			rightTop = right.above();
		TestPlayer player = GT.player(h, p(4, 2, 7));
		benchOnto(h, player, left.below(), Direction.UP);
		benchOnto(h, player, left, Direction.UP);
		benchOnto(h, player, leftTop, Direction.EAST);
		benchOnto(h, player, right.below(), Direction.UP);
		benchOnto(h, player, right, Direction.UP);
		h.assertTrue(hangs(h, middle, Hang.WEST), "the middle bench should keep to the stack it hangs from when a "
			+ "second comes alongside, is " + h.getBlockState(middle));
		GT.click(h, player, middle, Direction.NORTH, 0.5, ModBlocks.ROUND_FLASK.asStack());
		h.assertTrue(h.getBlockState(middle).is(ModBlocks.ROUND_FLASK.get()) && hangs(h, middle, Hang.WEST),
			"a flask clicked into it should leave its bar where it was, is " + h.getBlockState(middle));

		GT.breakWith(h, left, new ItemStack(Items.IRON_PICKAXE));
		h.runAtTickTime(h.getTick() + 3, () -> {
			h.assertTrue(hangs(h, middle, Hang.EAST) && hangs(h, leftTop, Hang.EAST),
				"with the left stack's bottom gone, the middle bench should hang from the right stack and the left "
					+ "stack's upper bench from it, are " + h.getBlockState(middle) + " and "
					+ h.getBlockState(leftTop));
			GT.breakWith(h, right, new ItemStack(Items.IRON_PICKAXE));
			h.succeedWhen(() -> {
				for (BlockPos at : List.of(leftTop, middle, rightTop))
					h.assertTrue(h.getBlockState(at).isAir(), "with neither stack's bottom left, the bench at " + at
						+ " should come down, is " + h.getBlockState(at));
				List<ItemStack> fell = lyingIn(h, p(1, 1, 8), p(7, 5, 12));
				h.assertTrue(benchItems(fell) == 3, "the three should drop as benches, dropped " + fell);
			});
		});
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

	/**
	 * Every piece of lab glass clicked onto an empty bench goes into it (Taran, 2026-11-30: "Can you make every piece of
	 * glassware something you can right click onto a bench?"), the hand flask too: one off a stack of three, leaving two
	 * in hand, and one holding 600 mB of ethanol, which it holds there. An empty hand lifts that one back out as the
	 * flask again, holding its ethanol, and leaves the bench; set back, it goes back in, and the hand that set it, its
	 * last flask gone, lifts it straight back out. Clicked onto the floor, a flask stays in hand: it stands only in a
	 * bench.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 40)
	public static void everyPieceOfGlasswareClicksOntoABench(GameTestHelper h) {
		List<ItemStack> pieces = List.of(ModBlocks.ROUND_FLASK.asStack(), ModBlocks.GLASS_COLUMN.asStack(),
			ModBlocks.STILL_HEAD.asStack(), ModBlocks.COIL_CONDENSER.asStack(), ModBlocks.COW_RECEIVER.asStack(),
			ModBlocks.HOT_TUBE.asStack(), ModBlocks.SETTLING_FLASK.asStack(), ModBlocks.SEPARATING_FUNNEL.asStack(),
			new ItemStack(ModItems.FLASK.get(), 3), FlaskItem.of(Chemical.ETHANOL.stack(600)));
		BlockPos[] at = new BlockPos[pieces.size()];
		for (int i = 0; i < pieces.size(); i++) {
			// two rows, two blocks apart, so no piece meets another
			at[i] = p(2 + 3 * (i % 5), 2, 4 + 5 * (i / 5));
			h.setBlock(at[i], ModBlocks.LAB_BENCH.getDefaultState());
		}
		TestPlayer player = GT.player(h, p(8, 2, 1));
		h.runAtTickTime(2, () -> {
			for (int i = 0; i < pieces.size(); i++) {
				ItemStack piece = pieces.get(i);
				GT.click(h, player, at[i], Direction.NORTH, 0.5, piece.copy());
				BlockState state = h.getBlockState(at[i]);
				h.assertTrue(state.getBlock() instanceof LabGlassBlock && state.getBlock().asItem() == piece.getItem()
					&& state.getValue(LabGlassBlock.BENCH) && state.getValue(LabGlassBlock.BASE),
					piece.getHoverName().getString() + " clicked onto a bench should go into it, on its base, is "
						+ state);
				h.assertTrue(h.getBlockState(at[i].north()).isAir(), piece.getHoverName().getString()
					+ " should go into the bench, not beside it");
				int left = piece.getCount() - 1;
				h.assertTrue(player.getMainHandItem().getCount() == left, "setting " + piece.getHoverName().getString()
					+ " into the bench should take one from the hand, leaving " + left);
			}
			BlockPos stacked = at[8], full = at[9];
			h.assertTrue(((FlaskBlockEntity) h.getBlockEntity(stacked)).fluid().isEmpty(),
				"an empty flask in a bench should hold nothing");
			FlaskBlockEntity flask = (FlaskBlockEntity) h.getBlockEntity(full);
			h.assertTrue(flask.fluid().getFluid().isSame(Chemical.ETHANOL.fluid()) && flask.fluid().getAmount() == 600,
				"a flask of 600 mB of ethanol set in a bench should hold it there, holds " + flask.fluid().getAmount());

			ItemStack lifted = LabCarryTests.lift(h, player, full);
			FluidStack held = FlaskItem.contents(lifted);
			h.assertTrue(lifted.is(ModItems.FLASK.get()) && held.getFluid().isSame(Chemical.ETHANOL.fluid())
				&& held.getAmount() == 600 && LabGlassItem.kept(lifted) == null,
				"an empty hand should lift the flask out holding its 600 mB of ethanol, as a flask holds it, lifted "
					+ lifted + " " + lifted.getTag());
			h.assertTrue(isBench(h, full, true), "the flask lifted out, its bench should stay, left "
				+ h.getBlockState(full));
			GT.click(h, player, full, Direction.NORTH, 0.5, lifted);
			h.assertTrue(h.getBlockState(full).is(ModBlocks.FLASK.get())
				&& ((FlaskBlockEntity) h.getBlockEntity(full)).fluid().getAmount() == 600,
				"set back onto its bench, the flask should go back in, holding its ethanol");
			// setting its last flask down leaves the hand an emptied stack of flasks, which is an empty hand
			GT.click(h, player, full, Direction.NORTH, 0.5, player.getMainHandItem());
			ItemStack again = player.getMainHandItem();
			h.assertTrue(again.is(ModItems.FLASK.get()) && FlaskItem.contents(again).getAmount() == 600
				&& isBench(h, full, true),
				"the hand that set its last flask in should lift it straight back out, holds " + again + " " + again.getTag());

			BlockPos floor = p(8, 1, 13);
			GT.click(h, player, floor, Direction.UP, 0.5, new ItemStack(ModItems.FLASK.get()));
			h.assertTrue(h.getBlockState(floor.above()).isAir() && player.getMainHandItem().is(ModItems.FLASK.get()),
				"a flask clicked onto the floor should stay in hand, set " + h.getBlockState(floor.above()));
			h.succeed();
		});
	}

	/**
	 * A flask in a bench is lab glass holding a bucket at most, as the flask does: a bucket of water fills it, pipes draw
	 * on it and fill it with no molten metal and no gas. Mined with Silk Touch it comes away as the flask, holding its
	 * water, and leaves the bench; broken by hand it shatters, its water running down beside the bench, and gives no
	 * glass.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 40)
	public static void aFlaskInABenchIsLabGlass(GameTestHelper h) {
		BlockPos silkAt = p(4, 2, 4), brokenAt = p(9, 2, 4);
		h.setBlock(silkAt, benched(ModBlocks.FLASK.getDefaultState(), true));
		h.setBlock(brokenAt, benched(ModBlocks.FLASK.getDefaultState(), true));
		((FlaskBlockEntity) h.getBlockEntity(brokenAt)).setFluid(new FluidStack(Fluids.WATER, 1000));
		TestPlayer player = GT.player(h, p(6, 2, 1));
		h.runAtTickTime(2, () -> {
			GT.click(h, player, silkAt, Direction.NORTH, 0.5, new ItemStack(Items.WATER_BUCKET));
			FlaskBlockEntity flask = (FlaskBlockEntity) h.getBlockEntity(silkAt);
			h.assertTrue(flask.fluid().getFluid().isSame(Fluids.WATER) && flask.fluid().getAmount() == 1000
				&& player.getMainHandItem().is(Items.BUCKET), "a bucket of water should fill the flask");
			IFluidHandler pipe = h.getBlockEntity(silkAt).getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.UP)
				.orElseThrow(IllegalStateException::new);
			FluidStack drawn = pipe.drain(250, FluidAction.EXECUTE);
			h.assertTrue(drawn.getFluid().isSame(Fluids.WATER) && drawn.getAmount() == 250,
				"a pipe should draw on the flask's water, drew " + drawn.getAmount());
			flask.setFluid(FluidStack.EMPTY);
			h.assertTrue(pipe.fill(new FluidStack(ModFluids.molten(MoltenMetal.COPPER).source().get(), 250),
				FluidAction.EXECUTE) == 0 && pipe.fill(Chemical.CARBON_DIOXIDE.stack(250), FluidAction.EXECUTE) == 0,
				"a flask in a bench should take no molten metal and no gas, as a flask takes none");
			h.assertTrue(pipe.fill(new FluidStack(Fluids.WATER, 1500), FluidAction.EXECUTE) == 1000,
				"a pipe should fill the flask up to a bucket");

			List<ItemStack> silk = GT.breakWith(h, silkAt, LabCarryTests.silkPick());
			h.assertTrue(silk.size() == 1 && silk.get(0).is(ModItems.FLASK.get())
				&& FlaskItem.contents(silk.get(0)).getAmount() == 1000 && LabGlassItem.kept(silk.get(0)) == null,
				"Silk Touch should take the flask out whole, holding its water as a flask holds it, dropped " + silk);
			h.assertTrue(isBench(h, silkAt, true) && !waterBeside(h, silkAt),
				"Silk Touch should leave the flask's bench, spilling nothing, left " + h.getBlockState(silkAt));

			List<ItemStack> broken = GT.breakWith(h, brokenAt, ItemStack.EMPTY);
			h.assertTrue(broken.isEmpty(), "a flask in a bench broken by hand should drop nothing, dropped " + broken);
			h.assertTrue(isBench(h, brokenAt, true), "the flask broken, its bench should stay, left "
				+ h.getBlockState(brokenAt));
			h.assertTrue(waterBeside(h, brokenAt), "its bucket of water should run down beside the bench");
			h.succeed();
		});
	}

	/**
	 * An empty flask scoops up a source of liquid it is pointed at, a bucket of it, as a bucket does (Taran, 2026-11-30:
	 * "Flasks should also be able to pick up fluids like a bucket"): one off a stack of two, the other staying empty in
	 * hand, and the water is gone. Lava, which is Hot, it scoops too; molten copper, hotter than lab glass takes, it leaves
	 * where it is; and a flask already holding something scoops nothing.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 40)
	public static void anEmptyFlaskScoopsUpALiquidLikeABucket(GameTestHelper h) {
		BlockPos waterAt = p(4, 2, 4), lavaAt = p(10, 2, 4), keptAt = p(4, 2, 10), moltenAt = p(10, 2, 10);
		SeaWaterTests.pool(h, waterAt, Direction.UP);
		SeaWaterTests.pool(h, keptAt, Direction.UP);
		for (BlockPos at : new BlockPos[] { lavaAt, moltenAt })
			for (Direction side : Direction.Plane.HORIZONTAL)
				h.setBlock(at.relative(side), Blocks.GLASS);
		h.setBlock(lavaAt, Blocks.LAVA);
		h.setBlock(moltenAt, ModFluids.molten(MoltenMetal.COPPER).block().get());
		h.runAtTickTime(2, () -> {
			TestPlayer player = scooper(h, waterAt, new ItemStack(ModItems.FLASK.get(), 2));
			player.gameMode.useItem(player, h.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND);
			h.assertTrue(h.getBlockState(waterAt).isAir(), "the flask should scoop the water up, leaving "
				+ h.getBlockState(waterAt));
			h.assertTrue(player.getMainHandItem().is(ModItems.FLASK.get()) && player.getMainHandItem().getCount() == 1
				&& FlaskItem.contents(player.getMainHandItem()).isEmpty(), "one of the two flasks should stay empty");
			FluidStack scooped = player.getInventory().items.stream().map(FlaskItem::contents)
				.filter(f -> !f.isEmpty()).findFirst().orElse(FluidStack.EMPTY);
			h.assertTrue(scooped.getFluid().isSame(Fluids.WATER) && scooped.getAmount() == 1000,
				"the other should hold a bucket of water, holds " + scooped.getAmount() + " of "
					+ scooped.getDisplayName().getString());

			TestPlayer lava = scooper(h, lavaAt, new ItemStack(ModItems.FLASK.get()));
			lava.gameMode.useItem(lava, h.getLevel(), lava.getMainHandItem(), InteractionHand.MAIN_HAND);
			FluidStack hot = FlaskItem.contents(lava.getMainHandItem());
			h.assertTrue(h.getBlockState(lavaAt).isAir() && hot.getFluid().isSame(Fluids.LAVA) && hot.getAmount() == 1000,
				"a flask should scoop up lava, which is no hotter than Hot, holds " + hot.getAmount());

			TestPlayer molten = scooper(h, moltenAt, new ItemStack(ModItems.FLASK.get()));
			molten.gameMode.useItem(molten, h.getLevel(), molten.getMainHandItem(), InteractionHand.MAIN_HAND);
			h.assertTrue(h.getLevel().getFluidState(h.absolutePos(moltenAt)).isSource()
				&& FlaskItem.contents(molten.getMainHandItem()).isEmpty(),
				"a flask should leave molten copper, hotter than lab glass takes, where it is");

			TestPlayer kept = scooper(h, keptAt, FlaskItem.of(new FluidStack(Fluids.WATER, 300)));
			kept.gameMode.useItem(kept, h.getLevel(), kept.getMainHandItem(), InteractionHand.MAIN_HAND);
			h.assertTrue(water(h, keptAt) && FlaskItem.contents(kept.getMainHandItem()).getAmount() == 300,
				"a flask holding 300 mB should scoop nothing");
			h.succeed();
		});
	}

	/** A player standing over {@code pool}, looking straight down into it with {@code held} in hand. */
	static TestPlayer scooper(GameTestHelper h, BlockPos pool, ItemStack held) {
		TestPlayer player = GT.player(h, pool.above());
		player.setXRot(90);
		player.setItemInHand(InteractionHand.MAIN_HAND, held);
		return player;
	}
}
