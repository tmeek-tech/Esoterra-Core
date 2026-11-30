package com.mcremix.gametest;

import static com.mcremix.gametest.GT.p;

import java.util.ArrayList;
import java.util.List;

import com.mcremix.McRemix;
import com.mcremix.assembly.Blueprint;
import com.mcremix.assembly.SectionCoreBlock;
import com.mcremix.assembly.SectionCoreBlockEntity;
import com.mcremix.blastfurnace.BlastFurnaceSection;
import com.mcremix.blastfurnace.BlastFurnaceSection.Kind;
import com.mcremix.registry.ModAssembly;
import com.mcremix.registry.ModBlastFurnace;
import com.mcremix.registry.ModBlocks;
import com.mcremix.registry.ModRocket;
import com.mcremix.rocket.RocketSection;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * 0.63.0 (Taran: "Can you make it so multiblocks are placed one block at a time and assemble into the multiblock when
 * they're complete?"): every multiblock's item sets down a core, the rest is built round it from ordinary blocks, and
 * the whole assembles once the last is in; taken apart, it turns back into what it was built from. The checks every
 * multiblock shares, and the tests that run them all; each family's own tests try it the way a player builds it.
 */
@GameTestHolder(McRemix.ID)
@PrefixGameTestTemplate(false)
public class AssemblyTests {

	// ------------------------------------------------------------------------------------------------ helpers

	/** What a part's cell is built from: the core, a shell block, or nothing. */
	static Block builtFrom(Blueprint blueprint, int part) {
		return part == blueprint.core() ? blueprint.coreBlock() : blueprint.open(part) ? Blocks.AIR
			: blueprint.shell(part);
	}

	/** Lays a multiblock's core and shell round {@code core}, as a player builds it, but for the parts in {@code skip}. */
	static void lay(GameTestHelper h, Blueprint blueprint, BlockPos core, Direction facing, int... skip) {
		blueprint.lay(h.getLevel(), h.absolutePos(blueprint.origin(core, facing)), facing, skip);
	}

	/** That the multiblock round {@code core} has assembled: every one of its cells is its formed block. */
	static void assertFormed(GameTestHelper h, Blueprint blueprint, BlockPos core, Direction facing) {
		for (int part = 0; part < blueprint.parts(); part++) {
			BlockPos at = blueprint.at(core, part, facing);
			Block formed = blueprint.formedState(part, facing).getBlock();
			BlockState state = h.getBlockState(at);
			h.assertTrue(state.is(formed), blueprint.name() + " should have assembled: part " + part + " at " + at
				+ " should be " + formed + ", not " + state);
		}
	}

	/** That every cell round {@code core} is back to what it was built from, but those {@code gone}, which are empty. */
	static void assertTakenApart(GameTestHelper h, Blueprint blueprint, BlockPos core, Direction facing,
		BlockPos... gone) {
		List<BlockPos> empty = List.of(gone);
		for (int part = 0; part < blueprint.parts(); part++) {
			BlockPos at = blueprint.at(core, part, facing);
			assertTakenApart(h, blueprint, at, empty.contains(at) ? Blocks.AIR : builtFrom(blueprint, part));
		}
	}

	/** That every cell round {@code core} is back to what it was built from, but {@code gone}'s, holding {@code there}. */
	static void assertTakenApart(GameTestHelper h, Blueprint blueprint, BlockPos core, Direction facing, BlockPos gone,
		Block there) {
		for (int part = 0; part < blueprint.parts(); part++) {
			BlockPos at = blueprint.at(core, part, facing);
			assertTakenApart(h, blueprint, at, at.equals(gone) ? there : builtFrom(blueprint, part));
		}
	}

	private static void assertTakenApart(GameTestHelper h, Blueprint blueprint, BlockPos at, Block block) {
		BlockState state = h.getBlockState(at);
		h.assertTrue(state.is(block), blueprint.name() + " should have come apart: " + at + " should be " + block
			+ ", not " + state);
	}

	/** What the core at {@code core} still needs. */
	static Blueprint.Plan plan(GameTestHelper h, Blueprint blueprint, BlockPos core) {
		BlockPos abs = h.absolutePos(core);
		return blueprint.plan(h.getLevel(), abs, h.getLevel().getBlockState(abs));
	}

	/** How many of {@code stack}'s item lie loose round {@code at}. */
	static int loose(GameTestHelper h, BlockPos at, ItemStack stack) {
		int count = 0;
		for (ItemEntity entity : h.getLevel().getEntitiesOfClass(ItemEntity.class,
			new AABB(h.absolutePos(at)).inflate(1)))
			if (ItemStack.isSameItem(entity.getItem(), stack))
				count += entity.getItem().getCount();
		return count;
	}

	// ------------------------------------------------------------------------------------------------ every multiblock

	/**
	 * Every multiblock, laid block by block round its core facing north, assembles at the end of that tick; broken out
	 * of it, a block of its shell drops what was put there and the rest turns back into its core and shell.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 20)
	public static void everyMultiblockAssemblesAndComesApartAgain(GameTestHelper h) {
		List<Blueprint> blueprints = ModAssembly.blueprints();
		h.assertTrue(blueprints.size() == 14, "there should be fourteen multiblocks, not " + blueprints.size());
		BlockPos[] cores = new BlockPos[blueprints.size()];
		for (int i = 0; i < blueprints.size(); i++) {
			Blueprint blueprint = blueprints.get(i);
			BlockPos origin = p(i % 4 * 4, 2, i / 4 * 4);
			cores[i] = origin.offset(blueprint.offset(blueprint.core(), Direction.NORTH));
			lay(h, blueprint, cores[i], Direction.NORTH);
		}
		h.runAfterDelay(1, () -> {
			BlockPos[] broken = new BlockPos[blueprints.size()];
			for (int i = 0; i < blueprints.size(); i++) {
				Blueprint blueprint = blueprints.get(i);
				assertFormed(h, blueprint, cores[i], Direction.NORTH);
				// the first block of its shell, broken as a drill or an explosion breaks it
				int part = 0;
				while (part == blueprint.core() || blueprint.open(part))
					part++;
				broken[i] = blueprint.at(cores[i], part, Direction.NORTH);
				h.getLevel().destroyBlock(h.absolutePos(broken[i]), true);
				assertTakenApart(h, blueprint, cores[i], Direction.NORTH, broken[i]);
			}
			for (int i = 0; i < blueprints.size(); i++) {
				Blueprint blueprint = blueprints.get(i);
				int part = 0;
				while (part == blueprint.core() || blueprint.open(part))
					part++;
				ItemStack shell = new ItemStack(blueprint.shell(part));
				h.assertTrue(loose(h, broken[i], shell) == 1, blueprint.name() + " should drop the " + shell
					+ " broken out of it, once: " + loose(h, broken[i], shell));
			}
			h.succeed();
		});
	}

	// ------------------------------------------------------------------------------------------------ stacking

	/**
	 * A section's item set on top of a built section, anywhere on it, sits square on it, as the item that set a whole
	 * section down did: a bosh on a hearth, facing its way; an engine on a pad; a nose, whose core is a layer up, on a
	 * cargo hold.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 20)
	public static void aSectionsItemSetOnABuiltSectionSitsSquareOnIt(GameTestHelper h) {
		BlockPos hearth = p(1, 2, 1), pad = p(6, 2, 1), hold = p(1, 2, 6);
		BlastFurnaceSection.blueprint(Kind.HEARTH).build(h.getLevel(), h.absolutePos(hearth), Direction.EAST);
		RocketSection.blueprint(RocketSection.Kind.PAD).build(h.getLevel(), h.absolutePos(pad), Direction.NORTH);
		RocketSection.blueprint(RocketSection.Kind.CARGO).build(h.getLevel(), h.absolutePos(hold), Direction.NORTH);
		TestPlayer player = GT.player(h, p(5, 2, 5));
		// each on the top of a corner
		GT.click(h, player, hearth.offset(2, 1, 0), Direction.UP, 1, ModBlastFurnace.BOSH_ITEM.asStack());
		GT.click(h, player, pad.offset(0, 0, 2), Direction.UP, 1, ModRocket.ENGINE_ITEM.asStack());
		// sneaking, as onto a chest: a hold used opens
		player.setShiftKeyDown(true);
		GT.click(h, player, hold.offset(2, 1, 2), Direction.UP, 1, ModRocket.NOSE_ITEM.asStack());
		player.setShiftKeyDown(false);
		BlockState bosh = h.getBlockState(hearth.offset(1, 2, 1));
		h.assertTrue(bosh.is(ModBlastFurnace.BOSH_CORE.get()) && SectionCoreBlock.facing(bosh) == Direction.EAST,
			"a bosh's item on a hearth's corner should sit square on it, facing its way: " + bosh);
		h.assertBlockPresent(ModRocket.ENGINE_CORE.get(), pad.offset(1, 1, 1));
		h.assertBlockPresent(ModRocket.NOSE_CORE.get(), hold.offset(1, 3, 1));
		h.succeed();
	}

	// ------------------------------------------------------------------------------------------------ telling

	/**
	 * A core says what it still needs: used with an empty hand, how many of each block and how many cells something is
	 * in the way of; through goggles, the same as a list. Cleared and finished, using it assembles it.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 20)
	public static void aCoreSaysWhatItStillNeeds(GameTestHelper h) {
		Blueprint hearth = BlastFurnaceSection.blueprint(Kind.HEARTH);
		BlockPos origin = p(5, 2, 5), core = origin.offset(1, 1, 1);
		// two bricks of the floor and two casings of the ring left out, stone where one of the casings goes
		lay(h, hearth, core, Direction.NORTH, 0, 1, 9, 10);
		BlockPos stone = origin.offset(1, 1, 0);
		h.setBlock(stone, Blocks.STONE);
		Blueprint.Plan plan = plan(h, hearth, core);
		h.assertTrue(plan.missing().get(Blocks.BRICKS) == 2
			&& plan.missing().get(ModBlocks.STEEL_CASING.get()) == 2 && plan.blocked() == 1,
			"it should need two bricks and two casings, one blocked: " + plan.missing() + ", " + plan.blocked());

		TestPlayer player = GT.player(h, p(6, 2, 2));
		player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
		GT.click(h, player, core, Direction.NORTH, 0.5, ItemStack.EMPTY);
		String said = player.actionBar.isEmpty() ? "" : Keys.of(player.actionBar.get(player.actionBar.size() - 1));
		h.assertTrue(said.startsWith("[mcremix.assembly.needs]") && said.contains("2[block.minecraft.bricks]")
			&& said.contains("2[block.mcremix.steel_casing]") && said.contains("[mcremix.assembly.blocked]1"),
			"it should say what it needs and that one is in the way: " + said);

		SectionCoreBlockEntity be = (SectionCoreBlockEntity) h.getBlockEntity(core);
		List<Component> goggles = new ArrayList<>();
		be.addToGoggleTooltip(goggles, false);
		String read = Keys.of(goggles);
		h.assertTrue(read.contains("[mcremix.goggles.assembly.needs]") && read.contains("2[block.minecraft.bricks]")
			&& read.contains("[mcremix.assembly.blocked]1"), "goggles should list it too: " + read);

		// finished but for someone standing in it: nothing in the hearth is open, so it just assembles when used
		h.setBlock(stone, ModBlocks.STEEL_CASING.get());
		for (BlockPos at : new BlockPos[] { origin, origin.offset(1, 0, 0) })
			h.setBlock(at, Blocks.BRICKS);
		h.setBlock(origin.offset(0, 1, 0), ModBlocks.STEEL_CASING.get());
		GT.click(h, player, core, Direction.NORTH, 0.5, ItemStack.EMPTY);
		assertFormed(h, hearth, core, Direction.NORTH);
		h.succeed();
	}
}
