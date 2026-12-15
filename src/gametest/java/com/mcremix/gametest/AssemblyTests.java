package com.mcremix.gametest;

import static com.mcremix.gametest.GT.p;

import java.util.ArrayList;
import java.util.List;

import com.mcremix.McRemix;
import com.mcremix.arcfurnace.ArcFurnaceLayout;
import com.mcremix.assembly.Assembly;
import com.mcremix.assembly.Blueprint;
import com.mcremix.blastfurnace.BlastFurnaceSection;
import com.mcremix.blastfurnace.BlastFurnaceSection.Kind;
import com.mcremix.blastfurnace.HotBlastStove;
import com.mcremix.fluids.FluidPartMaterial;
import com.mcremix.registry.ModAssembly;
import com.mcremix.registry.ModBlocks;
import com.mcremix.registry.ModCreativeTab;
import com.mcremix.registry.ModFluidBlocks;
import com.mcremix.rocket.RocketSection;
import com.simibubi.create.AllBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * 0.63.0 (Taran: "Can you make it so multiblocks are placed one block at a time and assemble into the multiblock when
 * they're complete?") and 0.70.0 (Taran: "make them form when you place the right blocks down, rather than being
 * blocks of their own"): every multiblock is built of ordinary blocks and forms the moment its last block goes in, in
 * any order; taken apart, it turns back into them. The checks every multiblock shares, and the tests that run them all;
 * each family's own tests try it the way a player builds it.
 */
@GameTestHolder(McRemix.ID)
@PrefixGameTestTemplate(false)
public class AssemblyTests {

	// ------------------------------------------------------------------------------------------------ helpers

	/** Lays a multiblock's blocks at {@code origin} as a player builds it, but for the parts in {@code skip}. */
	static void lay(GameTestHelper h, Blueprint blueprint, BlockPos origin, Direction facing, int... skip) {
		blueprint.lay(h.getLevel(), h.absolutePos(origin), facing, skip);
	}

	/** Where a part of a multiblock at {@code origin} is. */
	static BlockPos at(Blueprint blueprint, BlockPos origin, int part, Direction facing) {
		return blueprint.at(origin, part, facing);
	}

	/**
	 * Sets {@code block} down at {@code at} as {@code player} would, on top of what is under it: sneaking, so what is
	 * under it, a girder or a furnace, takes no notice.
	 */
	static void place(GameTestHelper h, TestPlayer player, BlockPos at, Block block) {
		player.setShiftKeyDown(true);
		GT.click(h, player, at.below(), Direction.UP, 1, new ItemStack(block));
		player.setShiftKeyDown(false);
	}

	/** That the multiblock at {@code origin} has formed, faced {@code facing}: every cell its formed part. */
	static void assertFormed(GameTestHelper h, Blueprint blueprint, BlockPos origin, Direction facing) {
		for (int part = 0; part < blueprint.parts(); part++) {
			BlockPos at = at(blueprint, origin, part, facing);
			BlockState state = h.getBlockState(at);
			h.assertTrue(blueprint.part(state) == part && blueprint.facing(state) == facing, blueprint.name()
				+ " should have formed facing " + facing + ": part " + part + " at " + at + " is " + state);
		}
	}

	/** That none of the multiblock at {@code origin} has formed. */
	static void assertNotFormed(GameTestHelper h, Blueprint blueprint, BlockPos origin, Direction facing) {
		for (int part = 0; part < blueprint.parts(); part++) {
			BlockPos at = at(blueprint, origin, part, facing);
			h.assertTrue(blueprint.part(h.getBlockState(at)) < 0, blueprint.name() + " shouldn't have formed: " + at
				+ " is " + h.getBlockState(at));
		}
	}

	/** That every cell is back to what it was built of, but those {@code gone}, which are empty. */
	static void assertTakenApart(GameTestHelper h, Blueprint blueprint, BlockPos origin, Direction facing,
		BlockPos... gone) {
		List<BlockPos> empty = List.of(gone);
		for (int part = 0; part < blueprint.parts(); part++) {
			BlockPos at = at(blueprint, origin, part, facing);
			assertHolds(h, blueprint, at, empty.contains(at) ? Blocks.AIR : builtOf(blueprint, part));
		}
	}

	/** That every cell is back to what it was built of, but {@code gone}'s, which holds {@code there}. */
	static void assertTakenApart(GameTestHelper h, Blueprint blueprint, BlockPos origin, Direction facing, BlockPos gone,
		Block there) {
		for (int part = 0; part < blueprint.parts(); part++) {
			BlockPos at = at(blueprint, origin, part, facing);
			assertHolds(h, blueprint, at, at.equals(gone) ? there : builtOf(blueprint, part));
		}
	}

	private static Block builtOf(Blueprint blueprint, int part) {
		Block shell = blueprint.shell(part);
		return shell == null ? Blocks.AIR : shell;
	}

	private static void assertHolds(GameTestHelper h, Blueprint blueprint, BlockPos at, Block block) {
		BlockState state = h.getBlockState(at);
		h.assertTrue(state.is(block), blueprint.name() + " should have come apart: " + at + " should be " + block
			+ ", not " + state);
	}

	/** How many of {@code item} lie loose round {@code at}. */
	static int loose(GameTestHelper h, BlockPos at, Item item) {
		int count = 0;
		for (ItemEntity entity : h.getLevel().getEntitiesOfClass(ItemEntity.class,
			new AABB(h.absolutePos(at)).inflate(1)))
			if (entity.getItem().is(item))
				count += entity.getItem().getCount();
		return count;
	}

	static Block steelPipe() {
		return ModFluidBlocks.pipe(FluidPartMaterial.STEEL).get();
	}

	// ------------------------------------------------------------------------------------------------ forming

	/**
	 * Each multiblock forms the moment its last block goes in, set down by a player: the Arc Furnace its transformer
	 * core, the stove its steel pipe (faced east, as built), the pad its bars, facing whoever set them down. A hearth's
	 * last brick, by someone looking west, forms it facing east; and the bosh, ring and top already built on it form with
	 * it, one on another, facing as it does.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 20)
	public static void eachMultiblockFormsWhenItsLastBlockGoesIn(GameTestHelper h) {
		Blueprint arc = ArcFurnaceLayout.BLUEPRINT, stove = HotBlastStove.BLUEPRINT, pad = RocketSection.PAD;
		BlockPos arcAt = p(0, 2, 0), stoveAt = p(5, 2, 0), padAt = p(9, 2, 0), hearthAt = p(1, 2, 9);
		lay(h, arc, arcAt, Direction.NORTH, ArcFurnaceLayout.CORE);
		lay(h, stove, stoveAt, Direction.EAST, HotBlastStove.CORE);
		lay(h, pad, padAt, Direction.NORTH, pad.heart());
		lay(h, BlastFurnaceSection.blueprint(Kind.HEARTH), hearthAt, Direction.NORTH, 0);
		lay(h, BlastFurnaceSection.blueprint(Kind.BOSH), hearthAt.above(2), Direction.NORTH);
		lay(h, BlastFurnaceSection.blueprint(Kind.STACK), hearthAt.above(3), Direction.NORTH);
		lay(h, BlastFurnaceSection.blueprint(Kind.TOP), hearthAt.above(4), Direction.NORTH);

		// looking south, toward the furnaces: what faces them faces north
		TestPlayer player = GT.player(h, p(7, 2, 6));
		place(h, player, at(arc, arcAt, ArcFurnaceLayout.CORE, Direction.NORTH), ArcFurnaceLayout.transformerCore());
		place(h, player, at(stove, stoveAt, HotBlastStove.CORE, Direction.EAST), steelPipe());
		place(h, player, at(pad, padAt, pad.heart(), Direction.NORTH), AllBlocks.ANDESITE_BARS.get());
		TestPlayer west = GT.player(h, p(5, 2, 10));
		west.setYRot(90);
		place(h, west, hearthAt, Blocks.STONE_BRICKS);
		h.runAfterDelay(1, () -> {
			assertFormed(h, arc, arcAt, Direction.NORTH);
			assertFormed(h, stove, stoveAt, Direction.EAST);
			assertFormed(h, pad, padAt, Direction.NORTH);
			assertFormed(h, BlastFurnaceSection.blueprint(Kind.HEARTH), hearthAt, Direction.EAST);
			assertFormed(h, BlastFurnaceSection.blueprint(Kind.BOSH), hearthAt.above(2), Direction.EAST);
			assertFormed(h, BlastFurnaceSection.blueprint(Kind.STACK), hearthAt.above(3), Direction.EAST);
			assertFormed(h, BlastFurnaceSection.blueprint(Kind.TOP), hearthAt.above(4), Direction.EAST);
			h.succeed();
		});
	}

	/**
	 * Any multiblock, formed, comes apart when a block of it goes: the rest turns back into what it was built of, and
	 * the block broken drops what was built into its place, once.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 20)
	public static void everyMultiblockComesApartIntoWhatItWasBuiltOf(GameTestHelper h) {
		List<Blueprint> blueprints = ModAssembly.blueprints();
		h.assertTrue(blueprints.size() == 13, "there should be thirteen multiblocks, not " + blueprints.size());
		BlockPos[] origins = new BlockPos[blueprints.size()], broken = new BlockPos[blueprints.size()];
		for (int i = 0; i < blueprints.size(); i++) {
			// four to a row, three blocks deep; then the cyclotron's other parts (0.135.0), an RF cavity, the ion
			// injector and the target station, in a row of their own; and the two cyclotron magnets, seven blocks square
			// since 0.138.0, side by side across the back
			origins[i] = i < 8 ? p(i % 4 * 4, 2, i / 4 * 3) : i == 8 ? p(0, 2, 9) : i == 9 ? p(9, 2, 9)
				: p((i - 10) * 4, 2, 6);
			blueprints.get(i).build(h.getLevel(), h.absolutePos(origins[i]), Direction.NORTH);
		}
		for (int i = 0; i < blueprints.size(); i++) {
			Blueprint blueprint = blueprints.get(i);
			int part = 0;
			while (blueprint.open(part))
				part++;
			broken[i] = at(blueprint, origins[i], part, Direction.NORTH);
			h.getLevel().destroyBlock(h.absolutePos(broken[i]), true);
		}
		h.runAfterDelay(1, () -> {
			for (int i = 0; i < blueprints.size(); i++) {
				Blueprint blueprint = blueprints.get(i);
				assertTakenApart(h, blueprint, origins[i], Direction.NORTH, broken[i]);
				int part = 0;
				while (blueprint.open(part))
					part++;
				Item shell = blueprint.shell(part).asItem();
				h.assertTrue(loose(h, broken[i], shell) == 1, blueprint.name() + " should drop the " + shell
					+ " broken out of it, once: " + loose(h, broken[i], shell));
			}
			h.succeed();
		});
	}

	/**
	 * A block in a cell it leaves open keeps it from forming; broken out by a player, it forms then. A bosh with dirt in
	 * its middle, on a hearth.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 20)
	public static void aBlockInAnOpenCellKeepsItFromFormingUntilBroken(GameTestHelper h) {
		Blueprint bosh = BlastFurnaceSection.blueprint(Kind.BOSH);
		BlockPos hearthAt = p(5, 2, 5), boshAt = hearthAt.above(2), middle = boshAt.offset(1, 0, 1);
		BlastFurnaceSection.blueprint(Kind.HEARTH).build(h.getLevel(), h.absolutePos(hearthAt), Direction.SOUTH);
		lay(h, bosh, boshAt, Direction.SOUTH, 0);
		h.setBlock(middle, Blocks.DIRT);
		TestPlayer player = GT.player(h, p(6, 2, 2));
		place(h, player, at(bosh, boshAt, 0, Direction.SOUTH), steelPipe());
		h.startSequence()
			.thenExecuteAfter(1, () -> {
				assertNotFormed(h, bosh, boshAt, Direction.SOUTH);
				player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
				player.gameMode.destroyBlock(h.absolutePos(middle));
			})
			.thenExecuteAfter(1, () -> assertFormed(h, bosh, boshAt, Direction.SOUTH))
			.thenSucceed();
	}

	/**
	 * All built but for someone standing where it would stand, it waits for them to move, then forms: a chicken in a
	 * bosh's open middle.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 60)
	public static void someoneInTheWayHoldsItUntilTheyMove(GameTestHelper h) {
		Blueprint bosh = BlastFurnaceSection.blueprint(Kind.BOSH);
		BlockPos hearthAt = p(5, 2, 5), boshAt = hearthAt.above(2);
		BlastFurnaceSection.blueprint(Kind.HEARTH).build(h.getLevel(), h.absolutePos(hearthAt), Direction.NORTH);
		lay(h, bosh, boshAt, Direction.NORTH, 0);
		Chicken chicken = h.spawn(EntityType.CHICKEN, boshAt.offset(1, 0, 1));
		chicken.setNoAi(true);
		place(h, GT.player(h, p(6, 2, 2)), boshAt, steelPipe());
		h.startSequence()
			.thenExecuteAfter(Assembly.WAIT_EVERY + 2, () -> {
				assertNotFormed(h, bosh, boshAt, Direction.NORTH);
				chicken.discard();
			})
			.thenExecuteAfter(Assembly.WAIT_EVERY + 2, () -> assertFormed(h, bosh, boshAt, Direction.NORTH))
			.thenSucceed();
	}

	/**
	 * A section faces as the one under it does, whoever builds it; a hearth rebuilt under its bosh faces as the furnace
	 * over it does, not its builder; and a bosh set on nothing, or a top on a bosh, doesn't form at all.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 20)
	public static void aSectionFacesAsTheFurnaceItGoesInto(GameTestHelper h) {
		Blueprint hearth = BlastFurnaceSection.blueprint(Kind.HEARTH), bosh = BlastFurnaceSection.blueprint(Kind.BOSH),
			top = BlastFurnaceSection.blueprint(Kind.TOP);
		BlockPos furnaceAt = p(1, 2, 1), loneAt = p(8, 2, 1), wrongAt = p(8, 2, 8);
		hearth.build(h.getLevel(), h.absolutePos(furnaceAt), Direction.WEST);
		bosh.build(h.getLevel(), h.absolutePos(furnaceAt.above(2)), Direction.WEST);
		// a stone brick of the hearth knocked out, and put back by someone looking south: it faces west, as the bosh
		// does
		BlockPos brick = furnaceAt.offset(2, 0, 2);
		h.getLevel().destroyBlock(h.absolutePos(brick), false);
		lay(h, bosh, loneAt, Direction.NORTH, 0);
		hearth.build(h.getLevel(), h.absolutePos(wrongAt), Direction.NORTH);
		bosh.build(h.getLevel(), h.absolutePos(wrongAt.above(2)), Direction.NORTH);
		lay(h, top, wrongAt.above(3), Direction.NORTH, 0);
		TestPlayer player = GT.player(h, p(7, 2, 6));
		h.startSequence()
			.thenExecuteAfter(1, () -> {
				assertTakenApart(h, hearth, furnaceAt, Direction.WEST, brick);
				place(h, player, brick, Blocks.STONE_BRICKS);
				place(h, player, loneAt, steelPipe());
				place(h, player, wrongAt.above(3), ModBlocks.STEEL_CASING.get());
			})
			.thenExecuteAfter(1, () -> {
				assertFormed(h, hearth, furnaceAt, Direction.WEST);
				assertNotFormed(h, bosh, loneAt, Direction.NORTH);
				assertNotFormed(h, top, wrongAt.above(3), Direction.NORTH);
			})
			.thenSucceed();
	}

	// ------------------------------------------------------------------------------------------------ telling

	/**
	 * What someone looking at a multiblock half built is shown: the one it looks most like the start of, and what it
	 * still needs. A few stone bricks and casings in a hearth's pattern, a steel casing in hand, show the hearth; a lone
	 * row of stone bricks shows nothing; a formed hearth looked at through goggles shows the bosh that goes on it.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 20)
	public static void aHalfBuiltMultiblockIsGuessedAndSaysWhatItNeeds(GameTestHelper h) {
		Blueprint hearth = BlastFurnaceSection.blueprint(Kind.HEARTH);
		BlockPos begun = p(1, 2, 1), wall = p(8, 2, 1), formed = p(1, 2, 8);
		// its whole floor and three casings, stone where another goes
		lay(h, hearth, begun, Direction.NORTH, 9, 10, 11, 12, 13, 14);
		h.setBlock(begun.offset(0, 1, 1), Blocks.STONE);
		for (int x = 0; x < 3; x++)
			h.setBlock(wall.offset(x, 0, 0), Blocks.STONE_BRICKS);
		hearth.build(h.getLevel(), h.absolutePos(formed), Direction.NORTH);

		Blueprint.Plan plan = Assembly.guess(h.getLevel(), h.absolutePos(begun.offset(1, 0, 1)),
			ModBlocks.STEEL_CASING.get(), false);
		h.assertTrue(plan != null && plan.blueprint() == hearth && plan.origin().equals(h.absolutePos(begun)),
			"a begun hearth should be guessed: " + (plan == null ? null : plan.blueprint().name()));
		h.assertTrue(plan.missing().get(ModBlocks.STEEL_CASING.get()) == 5
			&& plan.missing().get(ModBlocks.CRUCIBLE.get()) == 1 && plan.blocked() == 1,
			"it should need five casings and a crucible, one in the way: " + plan.missing() + ", " + plan.blocked());
		String said = Keys.of(Assembly.needs(plan));
		h.assertTrue(said.startsWith("[esoterra_core.assembly.of][block.esoterra_core.blast_furnace_hearth][esoterra_core.assembly.needs]")
			&& said.contains("5[block.esoterra_core.steel_casing]") && said.contains("1[block.esoterra_core.crucible]")
			&& said.contains("[esoterra_core.assembly.blocked]1"), "it should say what it needs: " + said);

		h.assertTrue(Assembly.guess(h.getLevel(), h.absolutePos(wall), Blocks.STONE_BRICKS, false) == null,
			"a row of stone bricks shouldn't look like a furnace");
		Blueprint.Plan next = Assembly.guess(h.getLevel(), h.absolutePos(formed.offset(1, 1, 1)), null, true);
		h.assertTrue(next != null && next.blueprint() == BlastFurnaceSection.blueprint(Kind.BOSH)
			&& next.origin().equals(h.absolutePos(formed.above(2))) && next.missing().get(steelPipe()) == 8,
			"a formed hearth through goggles should show the bosh that goes on it: "
				+ (next == null ? null : next.blueprint().name()));
		h.succeed();
	}

	/**
	 * What a multiblock is shown as in JEI, Ponder and the quests is in no creative tab, no recipe makes it, it sets
	 * nothing down, and its tooltip says what the real one is built of.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 20)
	public static void whatAMultiblockIsShownAsSetsNothingDown(GameTestHelper h) {
		TestPlayer player = GT.player(h, p(5, 2, 5));
		for (Blueprint blueprint : ModAssembly.blueprints()) {
			ItemStack icon = blueprint.icon();
			h.assertTrue(ModAssembly.isIcon(icon.getItem()) && !ModCreativeTab.shown(icon.getItem()),
				blueprint.name() + "'s item should be in no creative tab");
			for (Recipe<?> recipe : h.getLevel().getRecipeManager().getRecipes())
				h.assertFalse(recipe.getResultItem(h.getLevel().registryAccess()).is(icon.getItem()),
					recipe.getId() + " shouldn't make " + blueprint.name());
			GT.click(h, player, p(5, 1, 7), Direction.UP, 1, icon.copy());
			h.assertTrue(h.getBlockState(p(5, 2, 7)).isAir(), blueprint.name() + "'s item shouldn't set anything down");
			List<Component> tooltip = new ArrayList<>();
			icon.getItem().appendHoverText(icon, h.getLevel(), tooltip, TooltipFlag.NORMAL);
			String said = Keys.of(tooltip);
			h.assertTrue(said.startsWith("[esoterra_core.assembly.built_from]"), "it should say what it is built of: " + said);
		}
		h.succeed();
	}
}
