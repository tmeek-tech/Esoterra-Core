package com.mcremix.gametest;

import static com.mcremix.gametest.GT.p;

import java.util.ArrayList;
import java.util.List;

import com.mcremix.McRemix;
import com.mcremix.assembly.Blueprint;
import com.mcremix.blastfurnace.BessemerConverterBlock;
import com.mcremix.blastfurnace.BessemerConverterBlockEntity;
import com.mcremix.blastfurnace.BlastFurnaceBlockEntity;
import com.mcremix.blastfurnace.BlastFurnaceBlockEntity.Status;
import com.mcremix.blastfurnace.BlastFurnaceRecipe;
import com.mcremix.blastfurnace.BlastFurnaceSection;
import com.mcremix.blastfurnace.BlastFurnaceSection.Kind;
import com.mcremix.blastfurnace.BlastFurnaceSectionBlock;
import com.mcremix.blastfurnace.BlastFurnaceStack;
import com.mcremix.blastfurnace.BlastFurnaceStack.Furnace;
import com.mcremix.blastfurnace.BlastFurnaceStack.Problem;
import com.mcremix.blastfurnace.HotBlastStove;
import com.mcremix.blastfurnace.HotBlastStoveBlock;
import com.mcremix.blastfurnace.HotBlastStoveBlockEntity;
import com.mcremix.crucible.CrucibleBlockEntity;
import com.mcremix.fluids.BlastFurnaceGasCloud;
import com.mcremix.fluids.Chemical;
import com.mcremix.fluids.MoltenMetal;
import com.mcremix.fluids.RoughMetalBlockEntity;
import com.mcremix.heat.HeatLevel;
import com.mcremix.kiln.SteelFurnaceBlockEntity;
import com.mcremix.moon.Moon;
import com.mcremix.registry.ModBlastFurnace;
import com.mcremix.registry.ModBlocks;
import com.mcremix.registry.ModCar;
import com.mcremix.registry.ModFluids;
import com.mcremix.registry.ModItems;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import com.simibubi.create.AllRecipeTypes;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.content.kinetics.fan.EncasedFanBlockEntity;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlockEntity;
import com.simibubi.create.content.processing.basin.BasinRecipe;
import com.simibubi.create.content.processing.recipe.HeatCondition;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ComparatorBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;

/**
 * 0.53.0 (Taran: "Should there be a blast furnace multiblock for making steel?", then "Yes please"): the blast furnace
 * stacked from sections, charged at its top, lit, blown by a fan or piped air and hot blast, its taphole running pig
 * iron onto what takes it and its notch letting slag out; the hot blast stove that heats its blast on gas; and the
 * Bessemer converter that blows its pig iron into steel and pours it.
 */
@GameTestHolder(McRemix.ID)
@PrefixGameTestTemplate(false)
public class BlastFurnaceTests {

	// ------------------------------------------------------------------------------------------------ helpers

	/** A section set down whole, with no questions asked, its lowest north-west corner at {@code origin}. */
	static void section(GameTestHelper h, Kind kind, BlockPos origin, Direction facing) {
		BlastFurnaceSectionBlock.build(h.getLevel(), kind, h.absolutePos(origin), facing);
	}

	/** A section's blocks laid as a player builds them, but for the parts in {@code skip}. */
	static void lay(GameTestHelper h, Kind kind, BlockPos origin, Direction facing, int... skip) {
		BlastFurnaceSection.blueprint(kind).lay(h.getLevel(), h.absolutePos(origin), facing, skip);
	}

	/** A hearth alone facing north, its lowest north-west corner at {@code origin}; returns its core. */
	static BlastFurnaceBlockEntity hearth(GameTestHelper h, BlockPos origin) {
		section(h, Kind.HEARTH, origin, Direction.NORTH);
		return core(h, origin);
	}

	/** A whole furnace facing north with {@code rings} stack rings, its hearth's lowest north-west corner at {@code origin}. */
	static BlastFurnaceBlockEntity furnace(GameTestHelper h, BlockPos origin, int rings) {
		section(h, Kind.HEARTH, origin, Direction.NORTH);
		section(h, Kind.BOSH, origin.above(2), Direction.NORTH);
		for (int ring = 0; ring < rings; ring++)
			section(h, Kind.STACK, origin.above(3 + ring), Direction.NORTH);
		section(h, Kind.TOP, origin.above(3 + rings), Direction.NORTH);
		return core(h, origin);
	}

	/** The hearth's core: the middle of its upper layer, which stays put whichever way it faces. */
	static BlastFurnaceBlockEntity core(GameTestHelper h, BlockPos origin) {
		return (BlastFurnaceBlockEntity) h.getBlockEntity(origin.offset(1, 1, 1));
	}

	/** The middle of a furnace's top. */
	static BlockPos topOf(BlockPos origin, int rings) {
		return origin.offset(1, 3 + rings, 1);
	}

	/** The block in front of a north-facing hearth's middle, on the ground: under the end of its runner. */
	static BlockPos runner(BlockPos origin) {
		return origin.offset(1, 0, -1);
	}

	/** What a furnace smelts, put into its top as funnels and chutes put it. */
	static void charge(GameTestHelper h, BlockPos origin, int rings, ItemStack... stacks) {
		IItemHandler top = items(h, topOf(origin, rings), Direction.UP);
		for (ItemStack stack : stacks) {
			if (stack.isEmpty())
				continue;
			ItemStack rest = ItemHandlerHelper.insertItem(top, stack.copy(), false);
			if (!rest.isEmpty())
				h.fail("its top should take all of " + stack + ", but " + rest + " was left over");
		}
	}

	static ItemStack[] burden(int ores, int coke, int flux) {
		return new ItemStack[] { new ItemStack(Items.RAW_IRON, ores), ModItems.COAL_COKE.asStack(coke),
			new ItemStack(Items.CALCITE, flux) };
	}

	/** Gives the furnace {@code iron} mB of pig iron in its hearth and {@code slag} slag, as if it had made them. */
	static void hold(BlastFurnaceBlockEntity core, int iron, int slag) {
		CompoundTag tag = core.saveWithoutMetadata();
		tag.put("Iron", MoltenMetal.PIG_IRON.stack(iron).writeToNBT(new CompoundTag()));
		tag.putInt("Slag", slag);
		core.load(tag);
	}

	/** Ores smelted so far: whole ones run down into the hearth, and how far through the one smelting now it is. */
	static float made(BlastFurnaceBlockEntity core) {
		return core.iron().getAmount() / (float) MoltenMetal.INGOT + core.progress();
	}

	static IItemHandler items(GameTestHelper h, BlockPos rel, Direction side) {
		return h.getBlockEntity(rel).getCapability(ForgeCapabilities.ITEM_HANDLER, side)
			.orElseThrow(() -> new IllegalStateException("no slots at " + rel + " from " + side));
	}

	static IFluidHandler fluids(GameTestHelper h, BlockPos rel, Direction side) {
		return h.getBlockEntity(rel).getCapability(ForgeCapabilities.FLUID_HANDLER, side)
			.orElseThrow(() -> new IllegalStateException("no tanks at " + rel + " from " + side));
	}

	/** An encased fan at {@code at} blowing {@code blowing}, a creative motor behind it turning it at {@code rpm}. */
	static EncasedFanBlockEntity fan(GameTestHelper h, BlockPos at, Direction blowing, int rpm) {
		h.setBlock(at, AllBlocks.ENCASED_FAN.getDefaultState().setValue(BlockStateProperties.FACING, blowing));
		GT.motor(h, at.relative(blowing.getOpposite()), blowing, rpm);
		return (EncasedFanBlockEntity) h.getBlockEntity(at);
	}

	static void assertWhole(GameTestHelper h, Kind kind, BlockPos origin, Direction facing) {
		BlastFurnaceSectionBlock block = BlastFurnaceSectionBlock.of(kind);
		for (int part = 0; part < kind.parts(); part++) {
			BlockPos at = origin.offset(BlastFurnaceSection.offset(part, facing));
			BlockState state = h.getBlockState(at);
			h.assertTrue(state.is(block) && block.part(state) == part && block.facing(state) == facing,
				"part " + part + " of a " + kind + " should be at " + at + " facing " + facing + ", but there is " + state);
		}
	}

	/** How many of {@code item} lie loose over the square from {@code from} to {@code to}. */
	static int loose(GameTestHelper h, BlockPos from, BlockPos to, double inflate, Item item) {
		AABB box = new AABB(h.absolutePos(from)).minmax(new AABB(h.absolutePos(to))).inflate(inflate, 1, inflate);
		int count = 0;
		for (ItemEntity entity : h.getLevel().getEntitiesOfClass(ItemEntity.class, box))
			if (entity.getItem().is(item))
				count += entity.getItem().getCount();
		return count;
	}

	static int loose(GameTestHelper h, BlockPos origin, Item item) {
		return loose(h, origin, origin.offset(2, 1, 2), 0.45, item);
	}

	/** The translation keys of what a player was told on the action bar. */
	static List<String> said(TestPlayer player) {
		return player.actionBar.stream().map(Keys::of).toList();
	}

	static void sneakWrench(GameTestHelper h, TestPlayer fitter, BlockPos rel) {
		fitter.setItemInHand(InteractionHand.MAIN_HAND, AllItems.WRENCH.asStack());
		BlockPos at = h.absolutePos(rel);
		BlockState state = h.getLevel().getBlockState(at);
		((IWrenchable) state.getBlock()).onSneakWrenched(state, new UseOnContext(fitter, InteractionHand.MAIN_HAND,
			new BlockHitResult(Vec3.atCenterOf(at).add(0, 0.5, 0), Direction.UP, at, false)));
	}

	static HotBlastStoveBlockEntity stove(GameTestHelper h, BlockPos origin, Direction facing) {
		BlockPos core = ModBlastFurnace.STOVE.get().build(h.getLevel(), h.absolutePos(origin), facing);
		return (HotBlastStoveBlockEntity) h.getLevel().getBlockEntity(core);
	}

	static IFluidHandler plinth(HotBlastStoveBlockEntity stove, Direction side) {
		return stove.getCapability(ForgeCapabilities.FLUID_HANDLER, side)
			.orElseThrow(() -> new IllegalStateException("no plinth from " + side));
	}

	/** Sets how hot a stove's checker bricks are. */
	static void bricks(HotBlastStoveBlockEntity stove, float celsius) {
		CompoundTag tag = stove.saveWithoutMetadata();
		tag.putFloat("Bricks", celsius);
		stove.load(tag);
	}

	static void assertStove(GameTestHelper h, BlockPos origin, Direction facing) {
		List<BlockPos> parts = HotBlastStove.parts(origin, facing);
		for (int part = 0; part < parts.size(); part++) {
			BlockState state = h.getBlockState(parts.get(part));
			h.assertTrue(state.is(ModBlastFurnace.STOVE.get()) && HotBlastStoveBlock.part(state) == part
				&& HotBlastStoveBlock.facing(state) == facing, "part " + part + " of a stove should be at "
					+ parts.get(part) + " facing " + facing + ", but there is " + state);
		}
	}

	/**
	 * Copies the blocks in the box from {@code from}, {@code size} big, to {@code to}, mirrored, as a schematic printed
	 * mirrored sets them down.
	 */
	static void copyMirrored(GameTestHelper h, BlockPos from, BlockPos size, BlockPos to, Mirror mirror) {
		for (int x = 0; x < size.getX(); x++)
			for (int y = 0; y < size.getY(); y++)
				for (int z = 0; z < size.getZ(); z++) {
					BlockState state = h.getBlockState(from.offset(x, y, z));
					int mx = mirror == Mirror.FRONT_BACK ? size.getX() - 1 - x : x;
					int mz = mirror == Mirror.LEFT_RIGHT ? size.getZ() - 1 - z : z;
					h.setBlock(to.offset(mx, y, mz), state.mirror(mirror));
				}
	}

	static BessemerConverterBlockEntity converter(GameTestHelper h, BlockPos at, Direction facing) {
		h.setBlock(at, ModBlastFurnace.CONVERTER.getDefaultState().setValue(BessemerConverterBlock.FACING, facing));
		return (BessemerConverterBlockEntity) h.getBlockEntity(at);
	}

	// ------------------------------------------------------------------------------------------------ building

	/**
	 * A blast furnace goes up in sections of stone bricks, steel casing, steel pipes, a crucible and a hopper, each
	 * forming the moment its last block goes in: a hearth faces whoever finishes it, any way they face; each section on
	 * it faces as the one under it does, whoever finishes that one, so a furnace stacks straight.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 20)
	public static void aBlastFurnaceIsStackedFromSectionsEachFormedFromItsBlocks(GameTestHelper h) {
		BlockPos origin = p(2, 2, 4), east = p(10, 2, 1);
		// its bricks and casings first, then its crucible, by one looking south: it faces north, back at them
		lay(h, Kind.HEARTH, origin, Direction.NORTH, BlastFurnaceSection.CORE);
		TestPlayer player = GT.player(h, p(3, 2, 1));
		AssemblyTests.place(h, player, origin.offset(1, 1, 1), ModBlocks.CRUCIBLE.get());
		// finished by one looking west, a hearth faces east
		lay(h, Kind.HEARTH, east, Direction.EAST, 0);
		TestPlayer elsewhere = GT.player(h, p(14, 2, 2));
		elsewhere.setYRot(90);
		AssemblyTests.place(h, elsewhere, east.offset(BlastFurnaceSection.offset(0, Direction.EAST)),
			Blocks.STONE_BRICKS);
		TestPlayer west = GT.player(h, p(9, 2, 5));
		west.setYRot(90);
		h.startSequence()
			.thenExecuteAfter(1, () -> {
				assertWhole(h, Kind.HEARTH, origin, Direction.NORTH);
				assertWhole(h, Kind.HEARTH, east, Direction.EAST);
				// the bosh's pipes on the hearth, the last by one looking west; a ring and a top built on that
				lay(h, Kind.BOSH, origin.above(2), Direction.NORTH, 0);
				AssemblyTests.place(h, west, origin.above(2), AssemblyTests.steelPipe());
				lay(h, Kind.STACK, origin.above(3), Direction.EAST, 0);
				lay(h, Kind.TOP, origin.above(4), Direction.WEST, 0);
			})
			.thenExecuteAfter(1, () -> {
				assertWhole(h, Kind.BOSH, origin.above(2), Direction.NORTH);
				// the ring's last casing and the top's, by one looking west: each faces north, as the hearth
				AssemblyTests.place(h, west, origin.above(3).offset(BlastFurnaceSection.offset(0, Direction.EAST)),
					ModBlocks.STEEL_CASING.get());
				AssemblyTests.place(h, west, origin.above(4).offset(BlastFurnaceSection.offset(0, Direction.WEST)),
					ModBlocks.STEEL_CASING.get());
			})
			.thenExecuteAfter(1, () -> {
				assertWhole(h, Kind.STACK, origin.above(3), Direction.NORTH);
				assertWhole(h, Kind.TOP, origin.above(4), Direction.NORTH);
				Furnace furnace = BlastFurnaceStack.furnaceAt(h.getLevel(), h.absolutePos(origin.offset(1, 4, 1)));
				h.assertTrue(furnace != null && furnace.complete() && furnace.rings().size() == 1
					&& furnace.height() == 5, "stacked so, it should make a whole furnace with one ring, five blocks "
						+ "tall: " + furnace);
			})
			.thenSucceed();
	}

	/**
	 * 0.105.0 (Taran: "For the blast furnace, just build your recommended picks", the tapered furnace in blocks): each
	 * ring of the stack is a step narrower than the one under it, and the top's cone starts from its ring's width, so a
	 * furnace tapers to its top however many rings it has. Every part of a ring takes its course from what it stands on
	 * as the stack goes up, the top its ring's, and its shape narrows with it.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 20)
	public static void eachRingOfTheStackIsANarrowerCourseThanTheOneUnderIt(GameTestHelper h) {
		BlockPos four = p(1, 2, 1), one = p(6, 2, 1);
		furnace(h, four, 4);
		furnace(h, one, 1);
		double before = -1;
		for (int ring = 0; ring <= 4; ring++) {
			Kind kind = ring < 4 ? Kind.STACK : Kind.TOP;
			int expected = Math.min(ring, BlastFurnaceSection.MAX_RINGS - 1);
			for (BlockPos at : BlastFurnaceSection.parts(kind, h.absolutePos(four.above(3 + ring)), Direction.NORTH)) {
				BlockState state = h.getLevel().getBlockState(at);
				h.assertTrue(state.getBlock() instanceof BlastFurnaceSectionBlock
					&& state.getValue(BlastFurnaceSectionBlock.COURSE) == expected, (ring < 4 ? "ring " + ring
						: "the top") + " should be course " + expected + ", but " + at + " is " + state);
			}
			if (ring == 4)
				break;
			// the middle of its north side: its face steps in, ring by ring
			BlockPos middle = four.above(3 + ring).offset(BlastFurnaceSection.offset(1, Direction.NORTH));
			double face = h.getBlockState(middle).getShape(h.getLevel(), h.absolutePos(middle)).min(Direction.Axis.Z);
			h.assertTrue(face > before, "ring " + ring + "'s north face should stand further in than the one under it's, "
				+ "but is " + face + " after " + before);
			before = face;
		}
		BlockState top = h.getBlockState(one.offset(1, 4, 1));
		h.assertTrue(top.getValue(BlastFurnaceSectionBlock.COURSE) == 0,
			"the top of a furnace one ring tall should start from that ring's width: " + top);
		h.succeed();
	}

	/**
	 * Any block broken out of a section turns the rest of that section, and only that section, back into what it was
	 * built of, and drops what was built into its place: a casing for a player with a pickaxe, the crucible from its
	 * middle broken by anything else, nothing by hand, and into the hands of a player who wrenches it. A ring broken
	 * out of a furnace leaves the rest standing, and no furnace.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 20)
	public static void aBlastFurnaceSectionComesApartIntoWhatItWasBuiltFrom(GameTestHelper h) {
		Blueprint hearth = BlastFurnaceSection.blueprint(Kind.HEARTH);
		BlockPos picked = p(0, 2, 1), drilled = p(4, 2, 1), byHand = p(8, 2, 1), wrenched = p(12, 2, 1);
		for (BlockPos origin : new BlockPos[] { picked, drilled, byHand, wrenched })
			section(h, Kind.HEARTH, origin, Direction.NORTH);
		BlockPos whole = p(5, 2, 9);
		furnace(h, whole, 1);
		Item casing = ModBlocks.STEEL_CASING.get().asItem(), crucible = ModBlocks.CRUCIBLE.get().asItem();

		TestPlayer player = GT.player(h, p(7, 2, 6));
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_PICKAXE));
		// a corner of its upper layer, a casing, with a pickaxe
		player.gameMode.destroyBlock(h.absolutePos(picked.offset(2, 1, 0)));
		// its middle, the crucible, by anything else, as a drill or an explosion
		h.getLevel().destroyBlock(h.absolutePos(drilled.offset(1, 1, 1)), true);
		// a corner of its plinth, a brick, by hand
		player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
		player.gameMode.destroyBlock(h.absolutePos(byHand));
		// the back of its upper layer, sneaking with a wrench
		TestPlayer fitter = GT.player(h, p(13, 2, 6));
		sneakWrench(h, fitter, wrenched.offset(1, 1, 2));
		// a corner of the ring out of the middle of the whole furnace, with a pickaxe
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_PICKAXE));
		player.gameMode.destroyBlock(h.absolutePos(whole.offset(0, 3, 2)));

		h.runAfterDelay(1, () -> {
			AssemblyTests.assertTakenApart(h, hearth, picked, Direction.NORTH, picked.offset(2, 1, 0));
			h.assertTrue(loose(h, picked, casing) == 1 && loose(h, picked, crucible) == 0,
				"broken with a pickaxe, its casing should drop, once: " + loose(h, picked, casing));
			AssemblyTests.assertTakenApart(h, hearth, drilled, Direction.NORTH, drilled.offset(1, 1, 1));
			h.assertTrue(loose(h, drilled, crucible) == 1,
				"its middle broken by anything else should drop its crucible, once: " + loose(h, drilled, crucible));
			AssemblyTests.assertTakenApart(h, hearth, byHand, Direction.NORTH, byHand);
			h.assertTrue(loose(h, byHand, Items.BRICKS) == 0, "broken by hand it shouldn't drop");
			AssemblyTests.assertTakenApart(h, hearth, wrenched, Direction.NORTH, wrenched.offset(1, 1, 2));
			h.assertTrue(loose(h, wrenched, casing) == 0 && GT.count(fitter, casing) == 1,
				"wrenched, its casing should go into the wrencher's hands once: " + GT.count(fitter, casing));

			AssemblyTests.assertTakenApart(h, BlastFurnaceSection.blueprint(Kind.STACK), whole.above(3),
				Direction.NORTH, whole.offset(0, 3, 2));
			h.assertTrue(loose(h, whole.above(3), casing) == 1, "the ring's casing should drop once");
			assertWhole(h, Kind.HEARTH, whole, Direction.NORTH);
			assertWhole(h, Kind.BOSH, whole.above(2), Direction.NORTH);
			assertWhole(h, Kind.TOP, whole.above(4), Direction.NORTH);
			Furnace left = BlastFurnaceStack.furnaceAt(h.getLevel(), h.absolutePos(whole));
			h.assertTrue(left != null && left.problem() == Problem.NO_RING,
				"with its ring taken apart it should want one: " + left);
			h.succeed();
		});
	}

	/**
	 * Printed mirrored from a schematic, a section or a stove is set down whole, faced the mirrored way, and still comes
	 * apart as one: mirrored east to west, a hearth facing east faces west; mirrored north to south it still faces east,
	 * its sides swapped.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 20)
	public static void aMirroredSchematicSetsSectionsAndStovesDownWhole(GameTestHelper h) {
		Direction east = Direction.EAST;
		BlockPos hearthSize = new BlockPos(3, 2, 3), stoveSize = new BlockPos(2, HotBlastStove.HEIGHT, 2);
		Mirror[] mirrors = { Mirror.FRONT_BACK, Mirror.LEFT_RIGHT };
		for (int i = 0; i < 2; i++) {
			BlockPos hearthFrom = p(0, 2, 1 + 5 * i), hearthTo = p(4, 2, 1 + 5 * i);
			section(h, Kind.HEARTH, hearthFrom, east);
			copyMirrored(h, hearthFrom, hearthSize, hearthTo, mirrors[i]);
			assertWhole(h, Kind.HEARTH, hearthTo, mirrors[i].mirror(east));
			h.assertTrue(BlastFurnaceBlockEntity.coreOf(h.getLevel(), h.absolutePos(hearthTo)) != null,
				"the mirrored hearth should have its core " + mirrors[i]);
			BlockPos stoveFrom = p(9, 2, 1 + 5 * i), stoveTo = p(12, 2, 1 + 5 * i);
			stove(h, stoveFrom, east);
			copyMirrored(h, stoveFrom, stoveSize, stoveTo, mirrors[i]);
			assertStove(h, stoveTo, mirrors[i].mirror(east));
		}
		// one mirrored hearth broken anywhere comes apart, all of it
		h.getLevel().destroyBlock(h.absolutePos(p(4, 2, 1)), false);
		h.runAfterDelay(1, () -> {
			AssemblyTests.assertTakenApart(h, BlastFurnaceSection.blueprint(Kind.HEARTH), p(4, 2, 1), Direction.WEST,
				p(4, 2, 1));
			assertWhole(h, Kind.HEARTH, p(4, 2, 6), east);
			h.succeed();
		});
	}

	/**
	 * Taken apart, a furnace lets go of what is piped to it and goes out at once: a chute or pipe on a top that is no
	 * longer on its hearth stops taking from it and finds nothing there. With its ring put back, the top is the
	 * furnace's again.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 20)
	public static void aFurnaceTakenApartLetsGoOfWhatIsPipedToIt(GameTestHelper h) {
		BlockPos origin = p(5, 2, 5), top = topOf(origin, 1), side = origin.offset(0, 4, 1);
		BlastFurnaceBlockEntity core = furnace(h, origin, 1);
		charge(h, origin, 1, burden(2, 2, 2));
		h.assertTrue(core.light() == null, "it should light");
		LazyOptional<IItemHandler> chute = h.getBlockEntity(top).getCapability(ForgeCapabilities.ITEM_HANDLER,
			Direction.UP);
		LazyOptional<IFluidHandler> pipe = h.getBlockEntity(side).getCapability(ForgeCapabilities.FLUID_HANDLER,
			Direction.WEST);
		h.assertTrue(chute.isPresent() && pipe.isPresent(), "its top should take ore and give top gas");
		h.getLevel().destroyBlock(h.absolutePos(origin.offset(1, 3, 1)), false);
		h.startSequence()
			.thenExecuteAfter(1, () -> {
				h.assertFalse(chute.isPresent() || pipe.isPresent(),
					"a chute and a pipe on its top should let go once its ring is gone");
				h.assertFalse(h.getBlockEntity(top).getCapability(ForgeCapabilities.ITEM_HANDLER, Direction.UP)
					.isPresent() || h.getBlockEntity(side).getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.WEST)
						.isPresent(), "and find nothing there");
				h.assertTrue(!core.isLit() && core.status() == Status.INCOMPLETE,
					"taken apart it should go out at once: " + core.status());
				section(h, Kind.STACK, origin.above(3), Direction.NORTH);
			})
			.thenExecuteAfter(1, () -> {
				h.assertTrue(h.getBlockEntity(top).getCapability(ForgeCapabilities.ITEM_HANDLER, Direction.UP).isPresent()
					&& h.getBlockEntity(side).getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.WEST).isPresent()
					&& core.status() == Status.UNLIT, "with its ring back the top should be the furnace's again: "
						+ core.status());
			})
			.thenSucceed();
	}

	/**
	 * A hearth broken spills what the furnace held out of the breach: its burden and its slag drop there, and its pig
	 * iron runs out and sets as rough pig iron, all of it, while the rest of the hearth turns back into its bricks,
	 * casings and crucible. The bosh on it stays.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 20)
	public static void aBrokenHearthSpillsWhatTheFurnaceHeld(GameTestHelper h) {
		BlockPos origin = p(6, 2, 6), breach = origin.offset(2, 1, 0);
		BlastFurnaceBlockEntity core = furnace(h, origin, 1);
		charge(h, origin, 1, burden(6, 3, 2));
		hold(core, 360, 3);
		TestPlayer player = GT.player(h, p(7, 2, 2));
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_PICKAXE));
		player.gameMode.destroyBlock(h.absolutePos(breach));
		h.runAfterDelay(3, () -> {
			assertWhole(h, Kind.BOSH, origin.above(2), Direction.NORTH);
			Block rough = ModFluids.molten(MoltenMetal.PIG_IRON).rough().get();
			AssemblyTests.assertTakenApart(h, BlastFurnaceSection.blueprint(Kind.HEARTH), origin, Direction.NORTH,
				breach, rough);
			int set = h.getBlockEntity(breach) instanceof RoughMetalBlockEntity metal ? metal.amount : 0;
			h.assertTrue(set == 360, "its 360 mB of pig iron should set in the breach, not " + set + " mB");
			BlockPos far = origin.offset(2, 1, 2);
			h.assertTrue(loose(h, origin, far, 1.5, ModBlocks.STEEL_CASING.get().asItem()) == 1
				&& loose(h, origin, far, 1.5, ModBlocks.CRUCIBLE.get().asItem()) == 0,
				"only the casing broken out of it should drop");
			h.assertTrue(loose(h, origin, far, 1.5, Items.RAW_IRON) == 6
				&& loose(h, origin, far, 1.5, ModItems.COAL_COKE.get()) == 3
				&& loose(h, origin, far, 1.5, Items.CALCITE) == 2, "its burden should spill");
			h.assertTrue(loose(h, origin, far, 1.5, ModItems.SLAG.get()) == 3, "so should its slag");
			h.succeed();
		});
	}

	/**
	 * It works only stacked in order, a hearth, a bosh, one to four rings and a top, all facing alike, and says what is
	 * wrong: on its goggles, and to anyone who tries to light it. A whole one with no coke won't light either; with
	 * coke, flint and steel lights it. A section with no hearth under it is no furnace.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 20)
	public static void aBlastFurnaceWorksOnlyStackedInOrderAndSaysWhatIsWrong(GameTestHelper h) {
		Direction north = Direction.NORTH;
		BlockPos alone = p(0, 2, 0), boshOnly = p(4, 2, 0), noRing = p(8, 2, 0), noTop = p(12, 2, 0);
		BlockPos tooTall = p(0, 2, 4), outOfOrder = p(4, 2, 4), turned = p(8, 2, 4), tall = p(12, 2, 4);
		section(h, Kind.HEARTH, alone, north);
		section(h, Kind.HEARTH, boshOnly, north);
		section(h, Kind.BOSH, boshOnly.above(2), north);
		section(h, Kind.HEARTH, noRing, north);
		section(h, Kind.BOSH, noRing.above(2), north);
		section(h, Kind.TOP, noRing.above(3), north);
		section(h, Kind.HEARTH, noTop, north);
		section(h, Kind.BOSH, noTop.above(2), north);
		section(h, Kind.STACK, noTop.above(3), north);
		furnace(h, tooTall, 5);
		section(h, Kind.HEARTH, outOfOrder, north);
		section(h, Kind.STACK, outOfOrder.above(2), north);
		section(h, Kind.BOSH, outOfOrder.above(3), north);
		section(h, Kind.TOP, outOfOrder.above(4), north);
		section(h, Kind.HEARTH, turned, north);
		section(h, Kind.BOSH, turned.above(2), Direction.EAST);
		section(h, Kind.STACK, turned.above(3), north);
		section(h, Kind.TOP, turned.above(4), north);
		BlastFurnaceBlockEntity whole = furnace(h, tall, 4);
		BlockPos lone = p(2, 2, 10);
		section(h, Kind.BOSH, lone, north);

		Object[][] expected = { { alone, Problem.NO_BOSH }, { boshOnly, Problem.NO_RING }, { noRing, Problem.NO_RING },
			{ noTop, Problem.NO_TOP }, { tooTall, Problem.TOO_MANY_RINGS }, { outOfOrder, Problem.OUT_OF_ORDER },
			{ turned, Problem.TURNED }, { tall, Problem.NONE } };
		for (Object[] row : expected) {
			Furnace furnace = BlastFurnaceStack.furnaceAt(h.getLevel(), h.absolutePos((BlockPos) row[0]));
			h.assertTrue(furnace != null && furnace.problem() == row[1], "the stack at " + row[0] + " should be "
				+ row[1] + ", but is " + (furnace == null ? "no furnace" : furnace.problem()));
		}
		h.assertTrue(BlastFurnaceStack.furnaceAt(h.getLevel(), h.absolutePos(tall)).rings().size() == 4,
			"four rings should count");

		TestPlayer player = GT.player(h, p(13, 2, 9));
		GT.click(h, player, noTop.offset(1, 3, 2), Direction.SOUTH, .5, new ItemStack(Items.FLINT_AND_STEEL));
		h.assertTrue(player.actionBar.isEmpty() && !core(h, noTop).isLit(),
			"lit with no top, it should stay out, saying nothing (Taran asked for no pop-up): " + said(player));
		GT.click(h, player, tall.offset(1, 0, 2), Direction.SOUTH, .5, new ItemStack(Items.FLINT_AND_STEEL));
		h.assertTrue(player.actionBar.isEmpty() && !whole.isLit(),
			"a whole furnace with no coke should stay out, saying nothing: " + said(player));
		h.assertTrue(Keys.of(whole.light()).equals("[esoterra_core.blast_furnace.no_coke]"), "for want of coke");
		charge(h, tall, 4, ModItems.COAL_COKE.asStack());
		ItemStack flint = new ItemStack(Items.FLINT_AND_STEEL);
		GT.click(h, player, tall.offset(1, 0, 2), Direction.SOUTH, .5, flint);
		h.assertTrue(whole.isLit() && flint.getDamageValue() == 1, "with coke in it, flint and steel should light it");

		List<Component> lines = new ArrayList<>();
		((IHaveGoggleInformation) h.getBlockEntity(topOf(tall, 4))).addToGoggleTooltip(lines, false);
		String read = Keys.of(lines);
		h.assertTrue(read.contains("[esoterra_core.goggles.blast_furnace]") && read.contains("[esoterra_core.goggles.blast_furnace"
			+ ".rings]4"), "goggles on its top should read the furnace, four rings tall: " + read);
		lines.clear();
		((IHaveGoggleInformation) h.getBlockEntity(noTop.offset(0, 3, 0))).addToGoggleTooltip(lines, false);
		h.assertTrue(Keys.of(lines).contains("[" + Problem.NO_TOP.key() + "]"),
			"goggles on the ring with nothing on it should say it wants a top: " + Keys.of(lines));
		lines.clear();
		((IHaveGoggleInformation) h.getBlockEntity(lone)).addToGoggleTooltip(lines, false);
		h.assertTrue(Keys.of(lines).contains("[esoterra_core.goggles.blast_furnace.no_hearth]"),
			"a bosh on the ground should say it has no hearth: " + Keys.of(lines));
		ItemStack unused = new ItemStack(Items.FLINT_AND_STEEL);
		GT.click(h, player, lone.offset(1, 0, 2), Direction.SOUTH, .5, unused);
		h.assertTrue(player.actionBar.isEmpty() && unused.getDamageValue() == 0,
			"flint and steel on it should do nothing and say nothing: " + said(player));
		// a top on the ground takes no ore, saying nothing, and lets a block be built against it
		BlockPos loneTop = p(6, 2, 10);
		section(h, Kind.TOP, loneTop, north);
		player.actionBar.clear();
		GT.click(h, player, loneTop.offset(1, 0, 2), Direction.SOUTH, .5, new ItemStack(Items.STONE_BRICKS));
		h.assertTrue(h.getBlockState(loneTop.offset(1, 0, 3)).is(Blocks.STONE_BRICKS) && player.actionBar.isEmpty(),
			"stone bricks should be built against a top on the ground: " + said(player));
		ItemStack ore = new ItemStack(Items.RAW_IRON);
		GT.click(h, player, loneTop.offset(1, 0, 2), Direction.SOUTH, .5, ore);
		h.assertTrue(player.actionBar.isEmpty() && ore.getCount() == 1,
			"ore on it should stay in hand, with nothing said: " + said(player));
		h.succeed();
	}

	/**
	 * Each section offers what it should: its top takes ore, coke and flux from funnels above or beside it, each into
	 * their own slots, nothing else, and gives nothing back; any block of the hearth gives up slag, as hoppers take it;
	 * pipes fill the bosh's air and hot blast from its sides, not from above, and draw top gas off the top's sides. By
	 * hand, ore goes in at the top and an empty hand takes slag off the hearth; goggles read it from any block.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 20)
	public static void aBlastFurnaceTakesAndGivesAtTheRightSections(GameTestHelper h) {
		BlockPos origin = p(5, 2, 5);
		BlastFurnaceBlockEntity core = furnace(h, origin, 1);
		BlockPos top = origin.offset(0, 4, 0), bosh = origin.offset(2, 2, 1), ring = origin.offset(1, 3, 0);

		IItemHandler above = items(h, top, Direction.UP), beside = items(h, top, Direction.WEST);
		h.assertTrue(ItemHandlerHelper.insertItem(above, new ItemStack(Items.RAW_IRON, 10), false).isEmpty()
			&& ItemHandlerHelper.insertItem(beside, ModItems.COAL_COKE.asStack(3), false).isEmpty()
			&& ItemHandlerHelper.insertItem(beside, new ItemStack(Items.CALCITE, 2), false).isEmpty(),
			"its top should take ore, coke and flux");
		ItemStack cobble = new ItemStack(Items.COBBLESTONE, 4);
		h.assertTrue(ItemHandlerHelper.insertItem(above, cobble.copy(), false).getCount() == 4,
			"it should take nothing else");
		h.assertTrue(core.ores() == 10 && core.coke() == 3 && core.flux() == 2 && core.burden(0).is(Items.RAW_IRON)
			&& core.burden(BlastFurnaceBlockEntity.ORE_SLOTS).is(ModItems.COAL_COKE.get())
			&& core.burden(BlastFurnaceBlockEntity.ORE_SLOTS + BlastFurnaceBlockEntity.FUEL_SLOTS).is(Items.CALCITE),
			"each should go into its own slots: " + core.ores() + " ore, " + core.coke() + " coke, " + core.flux()
				+ " flux");
		h.assertTrue(beside.extractItem(0, 64, false).isEmpty(), "nothing should come back out of its top");
		h.assertFalse(h.getBlockEntity(ring).getCapability(ForgeCapabilities.ITEM_HANDLER, Direction.WEST).isPresent(),
			"a ring takes nothing in");

		hold(core, 0, 4);
		ItemStack slag = items(h, origin.offset(2, 0, 2), Direction.DOWN).extractItem(0, 3, false);
		h.assertTrue(slag.is(ModItems.SLAG.get()) && slag.getCount() == 3 && core.slag() == 1,
			"a hopper under any block of the hearth should take its slag: " + slag + ", " + core.slag() + " left");

		IFluidHandler boshSide = fluids(h, bosh, Direction.EAST);
		h.assertTrue(boshSide.fill(Chemical.AIR.stack(300), FluidAction.EXECUTE) == 300
			&& boshSide.fill(Chemical.HOT_BLAST.stack(200), FluidAction.EXECUTE) == 200,
			"pipes on the bosh's side should fill its air and its hot blast");
		h.assertTrue(boshSide.fill(CoolingTests.water(100), FluidAction.EXECUTE) == 0, "but no water");
		h.assertTrue(core.air().getAmount() == 300 && core.hotBlast().getAmount() == 200,
			"the core should hold them: " + core.air().getAmount() + " and " + core.hotBlast().getAmount());
		h.assertTrue(boshSide.drain(100, FluidAction.EXECUTE).isEmpty(), "nothing comes back out of the bosh");
		h.assertFalse(h.getBlockEntity(bosh).getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.UP).isPresent(),
			"nothing pipes into it from above or below");

		CompoundTag tag = core.saveWithoutMetadata();
		tag.put("Gas", Chemical.BLAST_FURNACE_GAS.stack(500).writeToNBT(new CompoundTag()));
		core.load(tag);
		IFluidHandler topSide = fluids(h, origin.offset(1, 4, 0), Direction.NORTH);
		FluidStack drawn = topSide.drain(400, FluidAction.EXECUTE);
		h.assertTrue(drawn.getFluid().isSame(Chemical.BLAST_FURNACE_GAS.fluid()) && drawn.getAmount() == 400
			&& core.gas().getAmount() == 100, "a pipe at the middle of the top's side should draw its top gas: "
				+ drawn.getAmount());
		h.assertTrue(topSide.fill(Chemical.AIR.stack(100), FluidAction.EXECUTE) == 0, "nothing pipes into its top");

		TestPlayer player = GT.player(h, p(6, 2, 2));
		ItemStack ore = new ItemStack(Items.RAW_IRON, 5);
		GT.click(h, player, top, Direction.UP, 0, ore);
		h.assertTrue(ore.isEmpty() && core.ores() == 15, "ore in the hand should go in at its top: " + core.ores());
		GT.click(h, player, origin.offset(1, 0, 0), Direction.NORTH, .5, ItemStack.EMPTY);
		h.assertTrue(GT.count(player, ModItems.SLAG.get()) == 1 && core.slag() == 0,
			"an empty hand on the hearth should take its slag");

		List<Component> lines = new ArrayList<>();
		((IHaveGoggleInformation) h.getBlockEntity(ring)).addToGoggleTooltip(lines, false);
		h.assertTrue(Keys.of(lines).contains("[esoterra_core.goggles.blast_furnace.burden]1532"),
			"goggles on its ring should read what it holds: " + Keys.of(lines));
		h.succeed();
	}

	/**
	 * Its top gives its gas out of the middle of each side alone (0.78.0, for any side of any of its blocks before), and
	 * a pipe joining one puts up a duct out to it there, which goes again with the pipe; a pipe there before the top
	 * formed has its duct from the start. Faced east, its ducts turn with it.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 20)
	public static void aPipeJoiningTheMiddleOfTheTopsSideGetsADuct(GameTestHelper h) {
		BlockPos origin = p(4, 2, 4);
		section(h, Kind.HEARTH, origin, Direction.EAST);
		section(h, Kind.BOSH, origin.above(2), Direction.EAST);
		section(h, Kind.STACK, origin.above(3), Direction.EAST);
		// faced east, the top's front middle (its north middle as drawn) is its east middle, its duct out to the east
		BlockPos east = origin.offset(2, 4, 1), north = origin.offset(1, 4, 0), corner = origin.offset(2, 4, 0);
		BlockState pipe = AssemblyTests.steelPipe().defaultBlockState().setValue(PipeBlock.EAST, true)
			.setValue(PipeBlock.WEST, true);
		h.setBlock(east.east(), pipe);
		section(h, Kind.TOP, origin.above(4), Direction.EAST);
		h.assertTrue(duct(h, east) && !duct(h, north) && !duct(h, origin.offset(1, 4, 2))
			&& !duct(h, origin.offset(0, 4, 1)), "formed beside a pipe, the top should have a duct out to it alone");
		BlockState piped = h.getBlockState(east);
		h.assertTrue(piped.getShape(h.getLevel(), h.absolutePos(east)).max(Direction.Axis.X) == 1,
			"its duct should be solid out to the pipe");

		h.setBlock(east.east(), Blocks.AIR);
		h.assertFalse(duct(h, east), "the pipe taken away, its duct should go");
		h.assertTrue(h.getBlockState(east).getShape(h.getLevel(), h.absolutePos(east)).max(Direction.Axis.X) < 1,
			"and its shape with it");
		h.setBlock(north.north(), pipe.setValue(PipeBlock.EAST, false).setValue(PipeBlock.WEST, false)
			.setValue(PipeBlock.NORTH, true).setValue(PipeBlock.SOUTH, true));
		h.assertTrue(duct(h, north), "a pipe joining another side's middle should put a duct up there");
		h.setBlock(corner.east(), pipe);
		h.assertFalse(duct(h, corner), "a corner has no duct, whatever joins it");

		for (Direction side : Direction.Plane.HORIZONTAL) {
			h.assertTrue(gives(h, east, side) == (side == Direction.EAST) && gives(h, north, side) == (side
				== Direction.NORTH), "the top's middles should give gas out of their outer sides alone: " + side);
			h.assertFalse(gives(h, corner, side), "a corner of the top should give no gas: " + side);
		}
		h.succeed();
	}

	static boolean duct(GameTestHelper h, BlockPos at) {
		return h.getBlockState(at).getValue(BlastFurnaceSectionBlock.DUCT);
	}

	static boolean gives(GameTestHelper h, BlockPos at, Direction side) {
		return h.getBlockEntity(at).getCapability(ForgeCapabilities.FLUID_HANDLER, side).isPresent();
	}

	// ------------------------------------------------------------------------------------------------ smelting

	/**
	 * Unlit, it waits; flint and steel on its hearth lights it, and its hearth and bosh glow. On 40 mB of air a tick it
	 * smelts its four raw iron into 360 mB of pig iron, two slag and as much top gas as blast, burning two coke and two
	 * flux (a coke for every two ores, a flux for every two). Piped off, the gas never flares. Beside it: one lit with no
	 * blast waits for it, one with no flux waits for flux, and one whose hearth is full stops.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 200)
	public static void aLitBlastFurnaceSmeltsOreIntoPigIronSlagAndTopGas(GameTestHelper h) {
		BlockPos working = p(0, 2, 4), noBlast = p(4, 2, 4), noFlux = p(8, 2, 4), full = p(12, 2, 4);
		BlastFurnaceBlockEntity furnace = furnace(h, working, 1), windless = furnace(h, noBlast, 1),
			fluxless = furnace(h, noFlux, 1), brimming = furnace(h, full, 1);
		for (BlockPos origin : new BlockPos[] { working, noBlast, full })
			charge(h, origin, 1, burden(4, 2, 2));
		charge(h, noFlux, 1, burden(4, 2, 0));
		hold(brimming, BlastFurnaceBlockEntity.IRON_HOLDS, 0);

		IFluidHandler bosh = fluids(h, working.offset(0, 2, 1), Direction.WEST);
		IFluidHandler top = fluids(h, working.offset(0, 4, 1), Direction.WEST);
		int[] airIn = { 0 }, gasOut = { 0 };
		boolean[] flared = { false };
		h.onEachTick(() -> {
			airIn[0] += bosh.fill(Chemical.AIR.stack(40), FluidAction.EXECUTE);
			gasOut[0] += top.drain(1000, FluidAction.EXECUTE).getAmount();
			flared[0] |= furnace.flaring();
			for (BlockPos origin : new BlockPos[] { noFlux, full })
				fluids(h, origin.offset(0, 2, 1), Direction.WEST).fill(Chemical.AIR.stack(40), FluidAction.EXECUTE);
		});
		TestPlayer player = GT.player(h, p(1, 2, 1));
		h.startSequence()
			.thenExecuteAfter(2, () -> {
				h.assertTrue(furnace.status() == Status.UNLIT && !furnace.isLit() && furnace.ores() == 4,
					"unlit, it should wait: " + furnace.status());
				ItemStack flint = new ItemStack(Items.FLINT_AND_STEEL);
				GT.click(h, player, working.offset(1, 0, 0), Direction.NORTH, .5, flint);
				h.assertTrue(furnace.isLit() && flint.getDamageValue() == 1,
					"flint and steel on its hearth should light it, and wear");
				h.assertTrue(h.getBlockState(working.offset(1, 1, 1)).getValue(BlastFurnaceSectionBlock.LIT)
					&& h.getBlockState(working.offset(0, 2, 0)).getValue(BlastFurnaceSectionBlock.LIT)
					&& !h.getBlockState(working.offset(0, 3, 0)).getValue(BlastFurnaceSectionBlock.LIT),
					"its hearth and bosh should glow, not its ring");
				for (BlastFurnaceBlockEntity other : new BlastFurnaceBlockEntity[] { windless, fluxless, brimming })
					h.assertTrue(other.light() == null, "the others should light too");
			})
			.thenExecuteAfter(5, () -> {
				h.assertTrue(furnace.status() == Status.WORKING && Math.abs(furnace.blastRate() - 40) < 1e-3,
					"it should be smelting on 40 mB of air a tick: " + furnace.status() + " at " + furnace.blastRate());
				h.assertTrue(windless.status() == Status.NO_BLAST && windless.progress() == 0,
					"with no blast it should wait for one: " + windless.status());
				h.assertTrue(fluxless.status() == Status.NO_FLUX && fluxless.ores() == 4,
					"with no flux it should wait for some: " + fluxless.status());
				h.assertTrue(brimming.status() == Status.HEARTH_FULL && brimming.iron().getAmount()
					== BlastFurnaceBlockEntity.IRON_HOLDS, "with its hearth full it should stop: " + brimming.status());
			})
			.thenWaitUntil(() -> h.assertTrue(furnace.iron().getAmount() == 360 && furnace.status()
				== Status.NOTHING_TO_SMELT, "waiting for four ores to run down as pig iron: " + furnace.iron()
					.getAmount() + " mB, " + furnace.status()))
			.thenExecute(() -> {
				int blast = airIn[0] - furnace.air().getAmount();
				h.assertTrue(blast >= 1600 && blast <= 1610, "four ores on one ring should take 1,600 mB of air, took "
					+ blast);
				h.assertTrue(gasOut[0] == blast && !flared[0], "every mB of blast should give a mB of top gas, all "
					+ "piped off: " + gasOut[0] + " of " + blast + (flared[0] ? ", and it flared" : ""));
				h.assertTrue(furnace.slag() == 2 && furnace.coke() == 0 && furnace.flux() == 0 && furnace.isLit(),
					"it should leave two slag, having burnt both coke and both flux, and stay lit: " + furnace.slag()
						+ " slag, " + furnace.coke() + " coke, " + furnace.flux() + " flux");
			})
			.thenSucceed();
	}

	/**
	 * An encased fan blowing into the bosh's side at 256 RPM gives it 16 mB of air a tick. A coke smelts two ores on
	 * one ring; with its only coke burnt, it goes out, its glow with it, and wants lighting again.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 200)
	public static void aFanBlowsTheFurnaceAndItGoesOutWhenItsCokeIsBurnt(GameTestHelper h) {
		BlockPos origin = p(6, 2, 5);
		BlastFurnaceBlockEntity furnace = furnace(h, origin, 1);
		charge(h, origin, 1, burden(8, 1, 4));
		EncasedFanBlockEntity fan = fan(h, origin.offset(-1, 2, 1), Direction.EAST, 256);
		h.assertTrue(furnace.light() == null, "it should light");
		h.runAtTickTime(10, () -> {
			h.assertTrue(fan.getAirFlowDirection() == Direction.EAST, "the fan should blow into the bosh, east, not "
				+ fan.getAirFlowDirection());
			h.assertTrue(furnace.status() == Status.WORKING && Math.abs(furnace.blastRate() - 16) < 1e-3,
				"at 256 RPM it should blow in 16 mB a tick: " + furnace.status() + " at " + furnace.blastRate());
		});
		h.startSequence()
			.thenWaitUntil(() -> {
				h.assertTrue(!furnace.isLit() && furnace.status() == Status.OUT_OF_COKE, "waiting for it to go out: "
					+ furnace.status());
				h.assertTrue(furnace.iron().getAmount() == 180, "one coke should smelt two ores, not "
					+ furnace.iron().getAmount() / 90f);
				h.assertFalse(h.getBlockState(origin.offset(1, 1, 1)).getValue(BlastFurnaceSectionBlock.LIT),
					"its glow should go out with it");
			})
			.thenExecuteAfter(20, () -> {
				h.assertTrue(furnace.status() == Status.OUT_OF_COKE, "it should go on saying it ran out of coke: "
					+ furnace.status());
				charge(h, origin, 1, ModItems.COAL_COKE.asStack());
			})
			.thenExecuteAfter(1, () -> h.assertTrue(furnace.status() == Status.UNLIT,
				"with coke charged it should want lighting: " + furnace.status()))
			.thenSucceed();
	}

	/**
	 * On the same 1,600 mB of blast, two coke's worth: cold air smelts four ores on one ring; hot blast smelts eight,
	 * twice as many on the same coke; and three rings smelt six, a half ore more a coke for each ring past the first.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 300)
	public static void hotBlastSmeltsTwiceTheOreOnTheSameCokeAndTallerFurnacesMore(GameTestHelper h) {
		BlockPos cold = p(1, 2, 4), hot = p(6, 2, 4), tall = p(11, 2, 4);
		BlastFurnaceBlockEntity coldOne = furnace(h, cold, 1), hotOne = furnace(h, hot, 1), tallOne = furnace(h, tall, 3);
		for (BlockPos origin : new BlockPos[] { cold, hot, tall })
			charge(h, origin, origin == tall ? 3 : 1, burden(16, 6, 8));
		for (BlastFurnaceBlockEntity f : new BlastFurnaceBlockEntity[] { coldOne, hotOne, tallOne })
			h.assertTrue(f.light() == null, "each should light");
		int[] left = { 1600, 1600, 1600 };
		BlockPos[] at = { cold, hot, tall };
		Chemical[] blown = { Chemical.AIR, Chemical.HOT_BLAST, Chemical.AIR };
		h.onEachTick(() -> {
			for (int i = 0; i < 3; i++)
				if (left[i] > 0)
					left[i] -= fluids(h, at[i].offset(0, 2, 1), Direction.WEST)
						.fill(blown[i].stack(Math.min(16, left[i])), FluidAction.EXECUTE);
		});
		h.succeedWhen(() -> {
			for (BlastFurnaceBlockEntity f : new BlastFurnaceBlockEntity[] { coldOne, hotOne, tallOne })
				h.assertTrue(f.status() == Status.NO_BLAST, "waiting for each to use up its blast: " + f.status());
			h.assertTrue(left[0] == 0 && left[1] == 0 && left[2] == 0, "each should have had all its blast");
			h.assertTrue(Math.abs(made(coldOne) - 4) < 0.1, "cold blast on one ring should smelt four ores, smelted "
				+ made(coldOne));
			h.assertTrue(Math.abs(made(hotOne) - 8) < 0.1, "hot blast should smelt twice as many, smelted "
				+ made(hotOne));
			h.assertTrue(Math.abs(made(tallOne) - 6) < 0.1, "three rings should smelt three ores a coke, smelted "
				+ made(tallOne));
			for (BlastFurnaceBlockEntity f : new BlastFurnaceBlockEntity[] { coldOne, hotOne, tallOne })
				h.assertTrue(f.coke() == 4 && f.cokeLeft() == 0, "each should have burnt just two coke: "
					+ (6 - f.coke()) + " taken, " + f.cokeLeft() + " mB of blast left in the last");
		});
	}

	// ------------------------------------------------------------------------------------------------ tapping

	/**
	 * The taphole stays plugged with nothing under the runner; over a sand mold on a depot it runs, at 15 mB a tick, the
	 * stream landing on the depot, until the mold is full, and a pig iron ingot breaks out of it; over a converter it
	 * runs all it has into it; and a redstone signal on the hearth keeps it plugged until it stops.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 200)
	public static void theTapholeRunsPigIronOntoWhatTakesItUnderTheRunner(GameTestHelper h) {
		BlockPos nothing = p(0, 2, 2), molds = p(4, 2, 2), converted = p(8, 2, 2), plugged = p(12, 2, 2);
		BlastFurnaceBlockEntity kept = hearth(h, nothing), cast = hearth(h, molds), poured = hearth(h, converted),
			stopped = hearth(h, plugged);
		for (BlastFurnaceBlockEntity core : new BlastFurnaceBlockEntity[] { kept, cast, poured, stopped })
			hold(core, 360, 0);
		BlockPos depot = runner(molds);
		h.setBlock(depot, AllBlocks.DEPOT.getDefaultState());
		IItemHandler depotItems = h.getBlockEntity(depot).getCapability(ForgeCapabilities.ITEM_HANDLER)
			.orElseThrow(IllegalStateException::new);
		depotItems.insertItem(0, ModBlocks.SAND_INGOT_MOLD.asStack(), false);
		BessemerConverterBlockEntity converter = converter(h, runner(converted), Direction.NORTH);
		BessemerConverterBlockEntity idle = converter(h, runner(plugged), Direction.NORTH);
		BlockPos redstone = plugged.offset(3, 0, 1);
		h.setBlock(redstone, Blocks.REDSTONE_BLOCK);

		h.startSequence()
			.thenExecuteAfter(3, () -> {
				h.assertTrue(!cast.tapping().isEmpty() && cast.iron().getAmount() < 360,
					"it should be running into the mold: " + cast.iron().getAmount() + " mB left");
				float onDepot = h.absolutePos(depot).getY() + 13 / 16f;
				h.assertTrue(Math.abs(cast.streamBottom() - onDepot) < 1e-3, "the stream should land on the depot, "
					+ "at y " + onDepot + ", not " + cast.streamBottom());
			})
			.thenExecuteAfter(27, () -> {
				h.assertTrue(kept.iron().getAmount() == 360 && kept.tapping().isEmpty(),
					"with nothing under its runner its taphole should stay plugged");
				h.assertTrue(cast.iron().getAmount() == 270 && cast.tapping().isEmpty(),
					"it should fill the mold, 90 mB, and wait: " + cast.iron().getAmount() + " mB left");
				h.assertTrue(poured.iron().isEmpty() && converter.pig() == 360,
					"it should run all its iron into the converter: " + converter.pig() + " mB in it");
				h.assertTrue(stopped.iron().getAmount() == 360 && idle.pig() == 0,
					"a redstone signal on the hearth should keep it plugged");
				h.setBlock(redstone, Blocks.AIR);
			})
			.thenWaitUntil(() -> {
				h.assertTrue(idle.pig() == 360, "with the signal gone it should run: " + idle.pig() + " mB in");
				h.assertTrue(depotItems.getStackInSlot(0).is(ModItems.PIG_IRON.get()),
					"a pig iron ingot should break out of the mold: " + depotItems.getStackInSlot(0));
			})
			.thenExecute(() -> h.assertTrue(cast.iron().getAmount() == 270, "with no mold left it should wait"))
			.thenSucceed();
	}

	/** A signal put on a hearth while its taphole runs plugs it on the next tick. */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 40)
	public static void aSignalPlugsARunningTapholeAtOnce(GameTestHelper h) {
		BlockPos origin = p(6, 2, 6), redstone = origin.offset(3, 0, 1);
		BlastFurnaceBlockEntity core = hearth(h, origin);
		hold(core, 360, 0);
		BessemerConverterBlockEntity converter = converter(h, runner(origin), Direction.NORTH);
		int[] held = { 0 };
		h.startSequence()
			.thenExecuteAfter(3, () -> {
				h.assertTrue(!core.tapping().isEmpty(), "it should be running into the converter");
				h.setBlock(redstone, Blocks.REDSTONE_BLOCK);
			})
			.thenExecuteAfter(1, () -> {
				held[0] = core.iron().getAmount();
				h.assertTrue(core.tapping().isEmpty() && held[0] > 0, "the signal should plug it on the next tick, "
					+ held[0] + " mB left");
			})
			.thenExecuteAfter(10, () -> h.assertTrue(core.iron().getAmount() == held[0]
				&& converter.pig() == 360 - held[0], "and it should stay plugged: " + core.iron().getAmount() + " mB, "
					+ "was " + held[0]))
			.thenSucceed();
	}

	/**
	 * Slag runs out of the notch into a chest under its trough, beside the hearth's left, one every half second; with
	 * nothing there it stays in the hearth; and a furnace whose hearth is full of slag stops.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 100)
	public static void slagRunsOutOfTheNotchIntoWhatStandsUnderItsTrough(GameTestHelper h) {
		BlockPos chested = p(1, 2, 2), bare = p(5, 2, 2), full = p(9, 2, 8);
		BlastFurnaceBlockEntity into = hearth(h, chested), left = hearth(h, bare);
		hold(into, 0, 3);
		hold(left, 0, 3);
		BlockPos chest = chested.offset(-1, 0, 1);
		h.setBlock(chest, Blocks.CHEST);
		BlastFurnaceBlockEntity furnace = furnace(h, full, 1);
		charge(h, full, 1, burden(4, 2, 2));
		hold(furnace, 0, BlastFurnaceBlockEntity.SLAG_HOLDS);
		h.assertTrue(furnace.light() == null, "it should light");
		IFluidHandler bosh = fluids(h, full.offset(0, 2, 1), Direction.WEST);
		h.onEachTick(() -> bosh.fill(Chemical.AIR.stack(40), FluidAction.EXECUTE));
		h.runAtTickTime(40, () -> {
			Container box = (Container) h.getBlockEntity(chest);
			h.assertTrue(ElectrolysisTests.count(box, ModItems.SLAG.get()) == 3 && into.slag() == 0,
				"its three slag should run out into the chest: " + ElectrolysisTests.count(box, ModItems.SLAG.get()));
			h.assertTrue(left.slag() == 3, "with nothing under its trough it should keep its slag");
			h.assertTrue(furnace.status() == Status.SLAG_FULL && furnace.iron().getAmount() <= 90,
				"with its hearth full of slag it should stop: " + furnace.status() + ", "
					+ furnace.iron().getAmount() + " mB made");
			h.succeed();
		});
	}

	/** Comparators read how full of iron a hearth is from any of its blocks, how hot a stove is, how full a converter. */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 40)
	public static void comparatorsReadTheHearthTheStoveAndTheConverter(GameTestHelper h) {
		BlockPos origin = p(1, 2, 2);
		BlastFurnaceBlockEntity hearth = hearth(h, origin);
		HotBlastStoveBlockEntity stove = stove(h, p(7, 2, 2), Direction.NORTH);
		BessemerConverterBlockEntity converter = converter(h, p(12, 2, 2), Direction.NORTH);
		BlockPos[] comparators = { origin.offset(3, 0, 0), p(9, 2, 2), p(13, 2, 2) };
		for (BlockPos at : comparators)
			h.setBlock(at, Blocks.COMPARATOR.defaultBlockState().setValue(ComparatorBlock.FACING, Direction.WEST));
		h.runAtTickTime(3, () -> {
			for (BlockPos at : comparators)
				h.assertTrue(CrucibleTests.signal(h, at) == 0, "empty and cold, each should read nothing");
			hold(hearth, 810, 0);
			bricks(stove, HotBlastStoveBlockEntity.HOTTEST);
			converter.fill(MoltenMetal.PIG_IRON.stack(810), FluidAction.EXECUTE);
		});
		h.runAtTickTime(12, () -> {
			h.assertTrue(CrucibleTests.signal(h, comparators[0]) == 8, "a hearth half full of iron should read 8 from "
				+ "its corner, not " + CrucibleTests.signal(h, comparators[0]));
			h.assertTrue(CrucibleTests.signal(h, comparators[1]) == 15, "a stove at its hottest should read 15, not "
				+ CrucibleTests.signal(h, comparators[1]));
			h.assertTrue(CrucibleTests.signal(h, comparators[2]) == 8, "a converter half full should read 8, not "
				+ CrucibleTests.signal(h, comparators[2]));
			h.succeed();
		});
	}

	// ------------------------------------------------------------------------------------------------ stoves

	/**
	 * A stove's brick plinth, a steel pipe at its corner, and its steel shell go up in any order, and it forms with the
	 * last, facing whichever way the pipe's corner puts its burner. Broken anywhere with a pickaxe, the rest turns back
	 * into what it was built of, the block broken drops what was put there, and the gas it held goes off into the air as
	 * a cloud.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 20)
	public static void aHotBlastStoveFormsFromItsBlocksAndComesApart(GameTestHelper h) {
		Blueprint blueprint = HotBlastStove.BLUEPRINT;
		BlockPos origin = p(3, 2, 4), east = p(9, 2, 10);
		BlockPos eastPipe = east.offset(HotBlastStove.offset(HotBlastStove.CORE, Direction.EAST));
		blueprint.lay(h.getLevel(), h.absolutePos(origin), Direction.NORTH, HotBlastStove.CORE);
		blueprint.lay(h.getLevel(), h.absolutePos(east), Direction.EAST, HotBlastStove.CORE);
		// both pipes set down by players looking south; the second stove's pipe is at the corner that faces it east
		TestPlayer player = GT.player(h, p(3, 2, 1));
		AssemblyTests.place(h, player, origin, AssemblyTests.steelPipe());
		AssemblyTests.place(h, GT.player(h, p(10, 2, 7)), eastPipe, AssemblyTests.steelPipe());
		BlockPos broken = origin.offset(1, 5, 1);
		h.startSequence()
			.thenExecuteAfter(1, () -> {
				assertStove(h, origin, Direction.NORTH);
				assertStove(h, east, Direction.EAST);
				HotBlastStoveBlockEntity stove = (HotBlastStoveBlockEntity) h.getBlockEntity(origin);
				plinth(stove, Direction.WEST).fill(Chemical.BLAST_FURNACE_GAS.stack(500), FluidAction.EXECUTE);
				player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_PICKAXE));
				player.gameMode.destroyBlock(h.absolutePos(broken));
			})
			.thenExecuteAfter(1, () -> {
				AssemblyTests.assertTakenApart(h, blueprint, origin, Direction.NORTH, broken);
				BlockPos top = origin.offset(1, 6, 1);
				int casings = loose(h, origin, top, 0.5, ModBlocks.STEEL_CASING.get().asItem());
				h.assertTrue(casings == 1 && loose(h, origin, top, 0.5, AssemblyTests.steelPipe().asItem()) == 0,
					"only the casing broken out of it should drop, once, not " + casings + " times");
				AABB about = new AABB(h.absolutePos(origin)).inflate(3);
				h.assertFalse(h.getLevel().getEntitiesOfClass(BlastFurnaceGasCloud.class, about).isEmpty(),
					"its gas should go off as a cloud");
				assertStove(h, east, Direction.EAST);
			})
			.thenSucceed();
	}

	/**
	 * With no gas, flint and steel won't light a stove; piped blast furnace gas, it lights, and burning 8 mB a tick at
	 * 0.2 °C a mB heats its bricks. A fan into its plinth fills its air, which stays air under 900 °C; once the bricks
	 * pass it, it comes out as hot blast for pipes to draw off. Fuel gas burns hotter, but the bricks stop at 1,300 °C,
	 * burning only what keeps them there.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 200)
	public static void aHotBlastStoveHeatsOnGasAndBlowsHotBlastOncePast900(GameTestHelper h) {
		BlockPos origin = p(3, 2, 4);
		HotBlastStoveBlockEntity stove = stove(h, origin, Direction.NORTH);
		TestPlayer player = GT.player(h, p(3, 2, 1));
		GT.click(h, player, origin, Direction.NORTH, .5, new ItemStack(Items.FLINT_AND_STEEL));
		h.assertTrue(!stove.isLit() && player.actionBar.isEmpty(),
			"with no gas it should stay out, saying nothing (Taran asked for no pop-up): " + said(player));
		h.assertTrue(Keys.of(stove.light()).equals("[esoterra_core.hot_blast_stove.no_gas]"), "for want of gas");
		IFluidHandler side = plinth(stove, Direction.WEST);
		h.assertTrue(side.fill(CoolingTests.water(100), FluidAction.EXECUTE) == 0, "no water goes in");
		h.assertTrue(side.fill(Chemical.BLAST_FURNACE_GAS.stack(1000), FluidAction.EXECUTE) == 1000,
			"a pipe should fill it with blast furnace gas");
		bricks(stove, 880);
		ItemStack flint = new ItemStack(Items.FLINT_AND_STEEL);
		GT.click(h, player, origin, Direction.NORTH, .5, flint);
		h.assertTrue(stove.isLit() && flint.getDamageValue() == 1
			&& h.getBlockState(origin).getValue(HotBlastStoveBlock.LIT), "with gas, flint and steel should light it");
		fan(h, origin.west(), Direction.EAST, 256);
		int[] drawn = { 0 };
		h.onEachTick(() -> drawn[0] += plinth(stove, Direction.EAST).drain(1000, FluidAction.EXECUTE).getAmount());

		HotBlastStoveBlockEntity rich = stove(h, p(10, 2, 4), Direction.NORTH);
		plinth(rich, Direction.WEST).fill(Chemical.FUEL_GAS.stack(1000), FluidAction.EXECUTE);
		bricks(rich, 1290);
		h.assertTrue(rich.light() == null, "fuel gas should light too");

		float[] was = new float[1];
		h.startSequence()
			.thenExecuteAfter(1, () -> was[0] = stove.bricks())
			.thenExecuteAfter(3, () -> {
				float rise = stove.bricks() - was[0];
				h.assertTrue(stove.burning() && rise > 3 * 1.6f - 0.7f && rise < 3 * 1.6f + 0.01f,
					"8 mB of blast furnace gas a tick should heat it about 1.6 °C a tick, less what it loses; rose "
						+ rise + " in 3 ticks");
				h.assertTrue(stove.air().getAmount() > 0 && drawn[0] == 0 && stove.blown() == 0,
					"under 900 °C the fan's air should stay air: " + stove.air().getAmount() + " mB held, "
						+ drawn[0] + " drawn");
			})
			.thenWaitUntil(() -> h.assertTrue(stove.blown() > 0, "waiting for it to blow hot: " + stove.bricks()))
			.thenExecute(() -> h.assertTrue(stove.bricks() >= HotBlastStoveBlockEntity.BLOWS_FROM - 2,
				"it should blow hot only once its bricks pass 900 °C: " + stove.bricks()))
			.thenExecuteAfter(20, () -> {
				h.assertTrue(drawn[0] >= 200, "a pipe should draw its hot blast off, drew " + drawn[0]);
				h.assertTrue(rich.bricks() <= HotBlastStoveBlockEntity.HOTTEST && rich.bricks() > 1290,
					"its bricks should stop at 1,300 °C: " + rich.bricks());
				int burnt = 1000 - rich.gas().getAmount();
				h.assertTrue(burnt < 80, "at its hottest it should burn only what keeps it there, burnt " + burnt);
			})
			.thenSucceed();
	}

	/**
	 * A stove whose gas runs out goes out, but gas coming again lights off its bricks if they are still over 600 °C; not
	 * if they've cooled under it. One put out with a shovel stays out, however hot, until lit again.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 100)
	public static void aStoveOutOfGasRelightsOffHotBricksButNotOnceDoused(GameTestHelper h) {
		HotBlastStoveBlockEntity hot = stove(h, p(2, 2, 4), Direction.NORTH),
			cool = stove(h, p(6, 2, 4), Direction.NORTH), doused = stove(h, p(10, 2, 4), Direction.NORTH);
		for (HotBlastStoveBlockEntity stove : new HotBlastStoveBlockEntity[] { hot, cool, doused }) {
			plinth(stove, Direction.WEST).fill(Chemical.HYDROGEN.stack(stove == doused ? 1000 : 16),
				FluidAction.EXECUTE);
			bricks(stove, stove == cool ? 500 : 700);
			h.assertTrue(stove.light() == null, "each should light");
		}
		TestPlayer player = GT.player(h, p(10, 2, 1));
		GT.click(h, player, p(10, 2, 4), Direction.NORTH, .5, new ItemStack(Items.IRON_SHOVEL));
		h.assertFalse(doused.isLit(), "a shovel should put it out");
		h.startSequence()
			.thenExecuteAfter(10, () -> {
				h.assertTrue(!hot.isLit() && !cool.isLit(), "out of gas, each should go out");
				for (HotBlastStoveBlockEntity stove : new HotBlastStoveBlockEntity[] { hot, cool })
					plinth(stove, Direction.WEST).fill(Chemical.HYDROGEN.stack(100), FluidAction.EXECUTE);
			})
			.thenExecuteAfter(5, () -> {
				h.assertTrue(hot.isLit(), "gas coming again should light off bricks still at " + hot.bricks() + " °C");
				h.assertFalse(cool.isLit(), "bricks at " + cool.bricks() + " °C shouldn't light it");
				h.assertFalse(doused.isLit(), "put out with a shovel it should stay out");
			})
			.thenSucceed();
	}

	static String goggles(HotBlastStoveBlockEntity stove) {
		List<Component> lines = new ArrayList<>();
		stove.addToGoggleTooltip(lines, false);
		return Keys.of(lines);
	}

	/**
	 * A redstone signal into its plinth (0.142.0) shuts a lit stove's burner and air: shut and over 900 °C, it cracks
	 * methane, 8 mB a tick, into twice that of hydrogen, drawn off its plinth's underside and never its sides, and a
	 * Carbon Black for every 250 mB, taken out of its plinth by a hopper or an empty hand; it blows no hot blast, and will
	 * not light. Hydrogen doesn't crack, nor methane in bricks under 900 °C, and goggles say so. With the signal gone,
	 * its hot bricks light it again.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 200)
	public static void aShutStoveCracksMethaneIntoHydrogenAndCarbonBlack(GameTestHelper h) {
		BlockPos origin = p(2, 2, 4), plainAt = p(6, 2, 4), coolAt = p(10, 2, 4);
		HotBlastStoveBlockEntity stove = stove(h, origin, Direction.NORTH), plain = stove(h, plainAt, Direction.NORTH),
			cool = stove(h, coolAt, Direction.NORTH);
		plinth(stove, Direction.WEST).fill(Chemical.METHANE.stack(1000), FluidAction.EXECUTE);
		plinth(stove, Direction.WEST).fill(Chemical.AIR.stack(1000), FluidAction.EXECUTE);
		plinth(plain, Direction.WEST).fill(Chemical.HYDROGEN.stack(1000), FluidAction.EXECUTE);
		plinth(cool, Direction.WEST).fill(Chemical.METHANE.stack(1000), FluidAction.EXECUTE);
		bricks(stove, 1300);
		bricks(plain, 1300);
		bricks(cool, 850);
		h.assertTrue(stove.light() == null, "it should light on methane");
		for (BlockPos at : new BlockPos[] { origin, plainAt, coolAt })
			h.setBlock(at.west(), Blocks.REDSTONE_BLOCK);
		TestPlayer player = GT.player(h, p(2, 2, 1));
		int[] cracked = new int[1];
		h.startSequence()
			.thenExecuteAfter(2, () -> {
				h.assertTrue(stove.isShut() && !stove.isLit(), "a signal should shut it, putting its flame out");
				h.assertTrue(Keys.of(stove.light()).equals("[esoterra_core.hot_blast_stove.shut]"),
					"shut, it should not light");
				h.assertTrue(stove.cracked() == HotBlastStoveBlockEntity.CRACK_RATE,
					"shut over 900 °C it should crack 8 mB of methane a tick, cracked " + stove.cracked());
				h.assertTrue(stove.blown() == 0 && stove.hotBlast().isEmpty(), "shut, it should blow no hot blast");
				h.assertTrue(goggles(stove).contains("[esoterra_core.goggles.hot_blast_stove.cracking]"),
					"goggles should say it is cracking: " + goggles(stove));
				h.assertTrue(plain.cracked() == 0
					&& goggles(plain).contains("[esoterra_core.goggles.hot_blast_stove.cracks_only]"),
					"hydrogen shouldn't crack, and goggles should say what does: " + goggles(plain));
				h.assertTrue(cool.cracked() == 0
					&& goggles(cool).contains("[esoterra_core.goggles.hot_blast_stove.cracks_from]"),
					"bricks at 850 °C shouldn't crack, and goggles should say so: " + goggles(cool));
				h.assertTrue(plinth(stove, Direction.WEST).drain(1000, FluidAction.SIMULATE).isEmpty()
					&& plinth(stove, Direction.WEST).drain(Chemical.HYDROGEN.stack(100), FluidAction.SIMULATE).isEmpty(),
					"its sides should never give its hydrogen, so a hot blast pipe can't fill with it");
			})
			.thenExecuteAfter(60, () -> {
				cracked[0] = 1000 - stove.gas().getAmount();
				h.assertTrue(cracked[0] >= 480 && cracked[0] <= 520, "it should have cracked about 8 mB a tick, "
					+ cracked[0] + " mB in 62 ticks");
				FluidStack hydrogen = plinth(stove, Direction.DOWN).drain(10000, FluidAction.EXECUTE);
				h.assertTrue(hydrogen.getFluid().isSame(Chemical.HYDROGEN.fluid())
					&& hydrogen.getAmount() == cracked[0] * HotBlastStoveBlockEntity.HYDROGEN_PER_GAS,
					"a pipe under its plinth should draw off twice as much hydrogen as it cracked methane, drew "
						+ hydrogen.getAmount() + " mB of " + hydrogen.getDisplayName().getString());
				int black = cracked[0] / HotBlastStoveBlockEntity.GAS_PER_CARBON_BLACK;
				h.assertTrue(items(h, origin, Direction.DOWN).extractItem(0, 64, true).getCount() == black,
					"a hopper under it should find a Carbon Black for every 250 mB, " + black);
				GT.click(h, player, origin, Direction.NORTH, .5, ItemStack.EMPTY);
				h.assertTrue(GT.count(player, ModItems.CARBON_BLACK.get()) == black && stove.carbonBlack().isEmpty(),
					"an empty hand should take them out: " + GT.count(player, ModItems.CARBON_BLACK.get()));
				h.assertTrue(stove.bricks() < 1300 - 40, "cracking should cool its bricks, 0.1 °C a mB: " + stove.bricks());
				h.setBlock(origin.west(), Blocks.AIR);
			})
			.thenExecuteAfter(3, () -> h.assertTrue(stove.isLit() && !stove.isShut() && stove.burning(),
				"with the signal gone, its hot bricks should light it again"))
			.thenSucceed();
	}

	// ------------------------------------------------------------------------------------------------ the converter

	/**
	 * A Bessemer converter takes only pig iron, and only stood upright. A fan into its wind box at 256 RPM blows 16 mB
	 * of air a tick through it, and 250 mB turns an ingot to steel; piped oxygen does it with 50. Tipped by its shaft
	 * it pours its steel onto a sand mold on a depot in front of it, a steel ingot breaks out, and stood back up it
	 * takes pig iron again.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 300)
	public static void aBessemerConverterBlowsPigIronIntoSteelAndPoursIt(GameTestHelper h) {
		BlockPos at = p(4, 3, 6), o2 = p(10, 3, 6);
		h.setBlock(at.below(), Blocks.STONE);
		h.setBlock(o2.below(), Blocks.STONE);
		BessemerConverterBlockEntity blown = converter(h, at, Direction.NORTH), oxy = converter(h, o2, Direction.NORTH);
		IFluidHandler mouth = blown.getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.UP)
			.orElseThrow(IllegalStateException::new);
		h.assertTrue(mouth.fill(MoltenMetal.STEEL.stack(90), FluidAction.EXECUTE) == 0
			&& mouth.fill(MoltenMetal.COPPER.stack(90), FluidAction.EXECUTE) == 0, "it should take only pig iron");
		h.assertTrue(mouth.fill(MoltenMetal.PIG_IRON.stack(90), FluidAction.EXECUTE) == 90, "it should take pig iron");
		EncasedFanBlockEntity fan = fan(h, at.east(), Direction.WEST, 256);
		BlockPos depot = at.north().below();
		h.setBlock(depot, AllBlocks.DEPOT.getDefaultState());
		IItemHandler depotItems = h.getBlockEntity(depot).getCapability(ForgeCapabilities.ITEM_HANDLER)
			.orElseThrow(IllegalStateException::new);
		depotItems.insertItem(0, ModBlocks.SAND_INGOT_MOLD.asStack(), false);

		oxy.fill(MoltenMetal.PIG_IRON.stack(180), FluidAction.EXECUTE);
		IFluidHandler windBox = oxy.getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.EAST)
			.orElseThrow(IllegalStateException::new);
		h.assertTrue(windBox.fill(Chemical.OXYGEN.stack(120), FluidAction.EXECUTE) == 120,
			"its wind box should take oxygen");

		BlockPos motor = at.west();
		h.startSequence()
			.thenExecuteAfter(4, () -> {
				h.assertTrue(fan.getAirFlowDirection() == Direction.WEST, "the fan should blow into its wind box");
				h.assertTrue(blown.blast() == BessemerConverterBlockEntity.Blast.AIR
					&& Math.abs(blown.blastRate() - 16) < 1e-3, "it should be blowing 16 mB of air a tick: "
						+ blown.blast() + " at " + blown.blastRate());
			})
			.thenExecuteAfter(6, () -> {
				h.assertTrue(oxy.pig() == 0 && oxy.steel() == 180, "two ingots should blow to steel on oxygen in a "
					+ "few ticks: " + oxy.pig() + " pig iron, " + oxy.steel() + " steel");
				int spare = windBox.getFluidInTank(1).getAmount();
				h.assertTrue(spare >= 15 && spare <= 22, "it should blow them on about 100 mB of its 120 mB of "
					+ "oxygen, leaving " + spare);
			})
			.thenWaitUntil(() -> h.assertTrue(blown.pig() == 0 && blown.steel() == 90, "waiting for the air to blow "
				+ "it to steel: " + blown.pig() + " pig iron, " + blown.steel() + " steel"))
			.thenExecute(() -> {
				h.assertTrue(blown.blast() == BessemerConverterBlockEntity.Blast.NONE || blown.pig() == 0,
					"blown through, it should stop");
				GT.motor(h, motor, Direction.EAST, -32);
			})
			.thenWaitUntil(() -> h.assertTrue(depotItems.getStackInSlot(0).is(ModItems.STEEL_INGOT.get()),
				"waiting for it to tip and pour a steel ingot: tipped " + blown.tilt + ", holds " + blown.stored()
					+ ", on the depot " + depotItems.getStackInSlot(0)))
			.thenExecute(() -> {
				h.assertTrue(blown.stored() == 0, "it should have poured all of it");
				h.assertTrue(mouth.fill(MoltenMetal.PIG_IRON.stack(90), FluidAction.EXECUTE) == 0,
					"tipped, it should take nothing");
				((CreativeMotorBlockEntity) h.getBlockEntity(motor)).generatedSpeed.setValue(32);
			})
			.thenWaitUntil(() -> h.assertTrue(blown.tilt == 0, "waiting for it to stand back up: " + blown.tilt))
			.thenExecute(() -> h.assertTrue(mouth.fill(MoltenMetal.PIG_IRON.stack(90), FluidAction.EXECUTE) == 90,
				"stood back up, it should take pig iron again"))
			.thenSucceed();
	}

	// ------------------------------------------------------------------------------------------------ pig iron

	/**
	 * A pig iron ingot melts back in a crucible over Searing heat, an ingot to 90 mB; and the ores the furnace smelts
	 * give 90 mB of pig iron each, a block of raw iron nine ingots' worth.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 200)
	public static void pigIronMeltsAtSearingAndTheFurnaceSmeltsEveryIronOre(GameTestHelper h) {
		CrucibleTests.searing(h, p(3, 2, 3));
		CrucibleBlockEntity crucible = CrucibleTests.crucible(h, p(3, 3, 3), Direction.SOUTH);
		h.assertTrue(crucible.insert(ModItems.PIG_IRON.asStack(), false).isEmpty(), "a pig iron ingot should go in");
		Item[] ores = { Items.RAW_IRON, Items.IRON_ORE, Items.DEEPSLATE_IRON_ORE };
		for (Item ore : ores) {
			BlastFurnaceRecipe recipe = BlastFurnaceRecipe.find(h.getLevel(), new ItemStack(ore)).orElse(null);
			h.assertTrue(recipe != null && recipe.result().getAmount() == 90
				&& MoltenMetal.of(recipe.result()) == MoltenMetal.PIG_IRON, ore + " should smelt to 90 mB of pig iron");
		}
		BlastFurnaceRecipe block = BlastFurnaceRecipe.find(h.getLevel(), new ItemStack(Items.RAW_IRON_BLOCK))
			.orElse(null);
		h.assertTrue(block != null && block.result().getAmount() == 810 && block.ores() == 9,
			"a block of raw iron should smelt to 810 mB, as nine ores");
		h.assertTrue(BlastFurnaceRecipe.find(h.getLevel(), new ItemStack(Items.RAW_GOLD)).isEmpty(),
			"it smelts only iron");
		h.runAtTickTime(150, () -> {
			h.assertTrue(CrucibleTests.metal(crucible, MoltenMetal.PIG_IRON) == 90,
				"pig iron should melt Searing, an ingot to 90 mB, not " + CrucibleTests.metal(crucible,
					MoltenMetal.PIG_IRON));
			h.succeed();
		});
	}

	/** Blast furnace gas burns in a Steel Furnace, but no hotter than Hot, however fast it comes. */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 200)
	public static void topGasBurnsInASteelFurnaceButOnlyHot(GameTestHelper h) {
		SteelFurnaceBlockEntity furnace = SteelFurnaceTests.pumped(h, p(4, 4, 4), Chemical.BLAST_FURNACE_GAS.fluid(),
			64);
		h.runAtTickTime(150, () -> {
			h.assertTrue(furnace.getHeat() == HeatLevel.HOT, "blast furnace gas should burn Hot at the most, burns "
				+ furnace.getHeat() + " at " + furnace.flow());
			h.succeed();
		});
	}

	/**
	 * Hot blast piped into a Steel Furnace (0.142.0), 4 mB for every mB of fuel, lifts its fuel's best a level but gives
	 * no more heat: coal tar at 4 mB a tick, Searing at most alone, burns Blazing on it, and blast furnace gas, Hot at
	 * most, Searing. Short of it, it burns as it would without; offered more, it takes only what its fuel needs; unlit,
	 * none.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 200)
	public static void hotBlastLiftsASteelFurnacesFuelALevel(GameTestHelper h) {
		BlockPos[] at = { p(2, 2, 3), p(6, 2, 3), p(10, 2, 3), p(2, 2, 8), p(6, 2, 8) };
		SteelFurnaceBlockEntity[] f = new SteelFurnaceBlockEntity[at.length];
		for (int i = 0; i < at.length; i++) {
			h.setBlock(at[i], ModBlocks.STEEL_FURNACE.getDefaultState());
			f[i] = SteelFurnaceTests.furnace(h, at[i]);
		}
		h.assertTrue(SteelFurnaceTests.pipes(f[4]).fill(Chemical.HOT_BLAST.stack(16), FluidAction.EXECUTE) == 0,
			"an unlit Steel Furnace should take no hot blast");
		int[] taken = new int[1];
		h.onEachTick(() -> {
			SteelFurnaceTests.burner(f[0]).fill(Chemical.COAL_TAR.stack(4), FluidAction.EXECUTE);
			SteelFurnaceTests.burner(f[1]).fill(Chemical.COAL_TAR.stack(4), FluidAction.EXECUTE);
			SteelFurnaceTests.burner(f[2]).fill(Chemical.BLAST_FURNACE_GAS.stack(4), FluidAction.EXECUTE);
			SteelFurnaceTests.burner(f[3]).fill(Chemical.COAL_TAR.stack(4), FluidAction.EXECUTE);
			for (int i = 0; i < 4; i++)
				SteelFurnaceTests.keepLit(f[i]);
			if (h.getTick() > 5) {
				int took = SteelFurnaceTests.pipes(f[1]).fill(Chemical.HOT_BLAST.stack(100), FluidAction.EXECUTE);
				if (h.getTick() > 40 && h.getTick() <= 80)
					taken[0] += took;
				SteelFurnaceTests.pipes(f[2]).fill(Chemical.HOT_BLAST.stack(16), FluidAction.EXECUTE);
				SteelFurnaceTests.pipes(f[3]).fill(Chemical.HOT_BLAST.stack(8), FluidAction.EXECUTE);
			}
		});
		h.succeedWhen(() -> {
			h.assertTrue(h.getTick() > 80, "waiting");
			h.assertTrue(f[0].getHeat() == HeatLevel.SEARING && !f[0].preheated(),
				"coal tar alone at 4 mB a tick should burn Searing, burns " + f[0].getHeat());
			h.assertTrue(f[1].getHeat() == HeatLevel.BLAZING && f[1].preheated() && !f[1].enriched(),
				"on hot blast it should burn Blazing, burns " + f[1].getHeat());
			h.assertTrue(f[2].getHeat() == HeatLevel.SEARING && f[2].preheated(),
				"blast furnace gas on hot blast should burn Searing, past its best, burns " + f[2].getHeat());
			h.assertTrue(f[3].getHeat() == HeatLevel.SEARING && !f[3].preheated(),
				"short of hot blast it should burn as it would without, burns " + f[3].getHeat());
			h.assertTrue(Math.abs(taken[0] - 40 * 16) <= 100, "offered 100 mB a tick, it should take only the 16 its "
				+ "fuel needs, about 640 mB in 40 ticks; took " + taken[0]);
		});
	}

	/** Carbon black (0.142.0) crafts into black dye, and a tyre pressed hot takes two in place of two of its six rubber. */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 20)
	public static void carbonBlackMakesTyresAndBlackDye(GameTestHelper h) {
		h.assertTrue(GT.craft(h, ModItems.CARBON_BLACK.get()).is(Items.BLACK_DYE), "carbon black should craft into black dye");
		Recipe<?> pressing = h.getLevel().getRecipeManager()
			.byKey(McRemix.asResource("compacting/tyre_from_carbon_black")).orElse(null);
		h.assertTrue(pressing instanceof BasinRecipe basin && basin.getType() == AllRecipeTypes.COMPACTING.getType()
			&& basin.getRequiredHeat() == HeatCondition.HEATED, "a tyre should be pressed hot with carbon black");
		BasinRecipe recipe = (BasinRecipe) pressing;
		int rubber = 0, black = 0, nuggets = 0;
		for (Ingredient ingredient : recipe.getIngredients()) {
			if (ingredient.test(ModCar.RUBBER.asStack()))
				rubber++;
			if (ingredient.test(ModItems.CARBON_BLACK.asStack()))
				black++;
			if (ingredient.test(ModItems.STEEL_NUGGET.asStack()))
				nuggets++;
		}
		h.assertTrue(rubber == 4 && black == 2 && nuggets == 2,
			"four rubber, two carbon black and two steel nuggets: " + rubber + ", " + black + ", " + nuggets);
		h.assertTrue(recipe.getResultItem(h.getLevel().registryAccess()).is(ModCar.TYRE.get()), "it should make a tyre");
		h.succeed();
	}

	// ------------------------------------------------------------------------------------------------ the moon

	/** On the moon there is no air to burn coke or gas in: neither a furnace nor a stove will light, and both say why. */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 20)
	public static void neitherAFurnaceNorAStoveLightsOnTheMoon(GameTestHelper h) {
		ServerLevel moon = h.getLevel().getServer().getLevel(Moon.LEVEL);
		h.assertTrue(moon != null, "the moon should be there");
		BlockPos at = MoonTests.above(h, moon);
		Direction north = Direction.NORTH;
		BlastFurnaceSectionBlock.build(moon, Kind.HEARTH, at, north);
		BlastFurnaceSectionBlock.build(moon, Kind.BOSH, at.above(2), north);
		BlastFurnaceSectionBlock.build(moon, Kind.STACK, at.above(3), north);
		BlastFurnaceSectionBlock.build(moon, Kind.TOP, at.above(4), north);
		BlastFurnaceBlockEntity core = (BlastFurnaceBlockEntity) moon.getBlockEntity(at.offset(1, 1, 1));
		Component why = core.light();
		core.tick();
		Status status = core.status();
		BlockPos stoveAt = at.offset(4, 0, 0);
		BlockPos stoveCore = ModBlastFurnace.STOVE.get().build(moon, stoveAt, north);
		HotBlastStoveBlockEntity stove = (HotBlastStoveBlockEntity) moon.getBlockEntity(stoveCore);
		stove.getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.WEST).orElseThrow(IllegalStateException::new)
			.fill(Chemical.HYDROGEN.stack(100), FluidAction.EXECUTE);
		Component stoveWhy = stove.light();
		MoonTests.leave(moon, at, at.above(2), at.above(3), at.above(4), stoveCore);
		h.assertTrue(why != null && Keys.of(why).equals("[esoterra_core.blast_furnace.no_air]") && !core.isLit(),
			"a furnace on the moon should stay out for want of air: " + (why == null ? "it lit" : Keys.of(why)));
		h.assertTrue(status == Status.NO_AIR, "and its goggles should say so: " + status);
		h.assertTrue(stoveWhy != null && Keys.of(stoveWhy).equals("[esoterra_core.blast_furnace.no_air]"),
			"so should a stove: " + (stoveWhy == null ? "it lit" : Keys.of(stoveWhy)));
		h.succeed();
	}
}
