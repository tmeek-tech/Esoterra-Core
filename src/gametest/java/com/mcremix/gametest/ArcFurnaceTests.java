package com.mcremix.gametest;

import static com.mcremix.gametest.GT.p;

import java.util.ArrayList;
import java.util.List;

import com.mcremix.McRemix;
import com.mcremix.arcfurnace.ArcFurnaceBlock;
import com.mcremix.arcfurnace.ArcFurnaceBlockEntity;
import com.mcremix.arcfurnace.ArcFurnaceLayout;
import com.mcremix.arcfurnace.ArcFurnacePartBlock;
import com.mcremix.assembly.Blueprint;
import com.mcremix.cooling.CoolantTanks;
import com.mcremix.electrolysis.CarbonElectrodeItem;
import com.mcremix.fluids.Chemical;
import com.mcremix.fluids.Patina;
import com.mcremix.heatsink.HeatSinkBlockEntity;
import com.mcremix.kinetics.Weathering;
import com.mcremix.registry.ModBlocks;
import com.mcremix.registry.ModItems;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.content.logistics.depot.DepotBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;

/**
 * 0.49.0 (Taran: "Can you make the arc furnace a cool, industrial-looking multiblock?"): the Arc Furnace three across
 * and four tall, reached from any of its blocks, melting with three electrodes cooled by its own water jacket, and
 * pouring what it made out of its spout; since 0.63.0 built a block at a time round its item and taken apart into what
 * it was built from.
 */
@GameTestHolder(McRemix.ID)
@PrefixGameTestTemplate(false)
public class ArcFurnaceTests {

	/** A whole furnace facing north, its lowest north-west corner at {@code origin}, as a structure sets it down. */
	static ArcFurnaceBlockEntity build(GameTestHelper h, BlockPos origin) {
		return build(h, origin, Direction.NORTH);
	}

	static ArcFurnaceBlockEntity build(GameTestHelper h, BlockPos origin, Direction facing) {
		BlockPos core = ArcFurnaceLayout.BLUEPRINT.build(h.getLevel(), h.absolutePos(origin), facing);
		return (ArcFurnaceBlockEntity) h.getLevel().getBlockEntity(core);
	}

	/** Where a part of the furnace at {@code origin} is, faced {@code facing}. */
	static BlockPos part(BlockPos origin, int part, Direction facing) {
		return origin.offset(ArcFurnaceLayout.offset(part, facing));
	}

	/** The core of a furnace facing north: the top of its back east corner, where its terminals are. */
	static BlockPos core(BlockPos origin) {
		return part(origin, ArcFurnaceLayout.CORE, Direction.NORTH);
	}

	/** The block under a north-facing furnace's spout, in front of its middle. */
	static BlockPos spout(BlockPos origin) {
		return origin.offset(ArcFurnaceLayout.POUR_TARGET);
	}

	/** Electrodes and what to melt, put in as funnels put them in. */
	static void load(GameTestHelper h, BlockPos origin, ItemStack... stacks) {
		ElectrolysisTests.feed(h, core(origin), stacks);
	}

	static ItemStack[] three() {
		return new ItemStack[] { ElectrolysisTests.electrode(), ElectrolysisTests.electrode(),
			ElectrolysisTests.electrode() };
	}

	/**
	 * Water piped into its jacket every tick and what comes back warm drawn off, as pipes would; returns how much has
	 * come back warm so far.
	 */
	static int[] jacketed(GameTestHelper h, ArcFurnaceBlockEntity furnace) {
		int[] warm = { 0 };
		h.onEachTick(() -> {
			if (furnace.isRemoved())
				return;
			CoolantTanks jacket = furnace.jacket();
			jacket.feed.fill(CoolingTests.water(1000), FluidAction.EXECUTE);
			warm[0] += jacket.output.drain(1000, FluidAction.EXECUTE).getAmount();
		});
		return warm;
	}

	/** A source of {@code volts} at {@code source}, wired across the furnace's terminals. */
	static void powered(GameTestHelper h, BlockPos source, BlockPos origin, float volts) {
		ElectrolysisTests.source(h, source, volts);
		ElectrolysisTests.wireUp(h, source, core(origin));
	}

	static float temperature(GameTestHelper h, BlockPos origin) {
		return FrictionHeatTests.air(h, core(origin)) + CoolingTests.rise(h, core(origin));
	}

	static void assertWhole(GameTestHelper h, BlockPos origin, Direction facing) {
		for (int part = 0; part < ArcFurnaceLayout.PARTS; part++) {
			BlockPos at = part(origin, part, facing);
			BlockState state = h.getBlockState(at);
			if (part == ArcFurnaceLayout.CORE)
				h.assertTrue(state.is(ModBlocks.ARC_FURNACE.get()) && ArcFurnaceBlock.facing(state) == facing,
					"its core should be at " + at + " facing " + facing + ": " + state);
			else
				h.assertTrue(state.is(ModBlocks.ARC_FURNACE_PART.get()) && ArcFurnacePartBlock.part(state) == part
					&& state.getValue(ArcFurnacePartBlock.FACING) == facing,
					"part " + part + " should be at " + at + " facing " + facing + ": " + state);
		}
	}

	static void assertGone(GameTestHelper h, BlockPos origin) {
		for (int x = 0; x < 3; x++)
			for (int y = 0; y < 4; y++)
				for (int z = 0; z < 3; z++) {
					BlockState state = h.getBlockState(origin.offset(x, y, z));
					h.assertTrue(state.isAir(), "the whole furnace should be gone, but " + state + " is left at "
						+ origin.offset(x, y, z));
				}
	}

	/** How many of {@code item} lie loose over the furnace's square at {@code origin}. */
	static int loose(GameTestHelper h, BlockPos origin, Item item) {
		AABB box = new AABB(h.absolutePos(origin)).minmax(new AABB(h.absolutePos(origin.offset(2, 3, 2))))
			.inflate(0.45, 1, 0.45);
		int count = 0;
		for (ItemEntity entity : h.getLevel().getEntitiesOfClass(ItemEntity.class, box))
			if (entity.getItem().is(item))
				count += entity.getItem().getCount();
		return count;
	}

	static IItemHandler items(GameTestHelper h, BlockPos rel, Direction side) {
		return h.getBlockEntity(rel).getCapability(ForgeCapabilities.ITEM_HANDLER, side)
			.orElseThrow(() -> new IllegalStateException("no slots at " + rel + " from " + side));
	}

	// ------------------------------------------------------------------------------------------------ built

	/**
	 * 0.63.0 (Taran: "Can you make it so multiblocks are placed one block at a time and assemble into the multiblock
	 * when they're complete?"): its item sets down only its transformer, and the furnace assembles round it the moment
	 * its last block goes in, in any order: the transformer last, facing whoever set it down; or a deck block last,
	 * facing whichever way the deck, girders and casing were built round the transformer.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 20)
	public static void anArcFurnaceAssemblesWhenItsLastBlockGoesIn(GameTestHelper h) {
		Blueprint blueprint = ArcFurnaceLayout.BLUEPRINT;
		// built round where it goes, then the transformer on top by someone looking south: it faces north, at them
		BlockPos north = p(2, 2, 4);
		blueprint.lay(h.getLevel(), h.absolutePos(north), Direction.NORTH, ArcFurnaceLayout.CORE);
		TestPlayer player = GT.player(h, p(3, 2, 1));
		ItemStack item = ModBlocks.ARC_FURNACE_ITEM.asStack(2);
		GT.click(h, player, core(north).below(), Direction.UP, 1, item);
		h.assertTrue(item.getCount() == 1, "setting it down should use up one item, " + item.getCount() + " left");

		// built facing east round a transformer set down facing north, a deck block in by hand last: it faces east
		BlockPos east = p(9, 2, 11);
		BlockPos transformer = part(east, ArcFurnaceLayout.CORE, Direction.EAST);
		blueprint.lay(h.getLevel(), h.absolutePos(east), Direction.EAST, ArcFurnaceLayout.CORE, 0);
		GT.click(h, player, transformer.below(), Direction.UP, 1, ModBlocks.ARC_FURNACE_ITEM.asStack());

		h.startSequence()
			.thenExecuteAfter(1, () -> {
				assertWhole(h, north, Direction.NORTH);
				ArcFurnaceBlockEntity furnace = (ArcFurnaceBlockEntity) h.getBlockEntity(core(north));
				h.assertTrue(furnace.pourTarget().equals(h.absolutePos(p(3, 2, 3))),
					"it should pour in front of its middle, towards them: " + furnace.pourTarget());
				h.assertTrue(h.getBlockState(transformer).is(ModBlocks.ARC_FURNACE_CORE.get()),
					"the transformer should wait for its deck: " + h.getBlockState(transformer));
				GT.click(h, player, part(east, 0, Direction.EAST).below(), Direction.UP, 1,
					AllBlocks.INDUSTRIAL_IRON_BLOCK.asStack());
			})
			.thenExecuteAfter(1, () -> {
				assertWhole(h, east, Direction.EAST);
				h.assertTrue(transformer.equals(p(9, 5, 13)),
					"faced east, its core should be at the back of its south side");
				ArcFurnaceBlockEntity eastward = (ArcFurnaceBlockEntity) h.getBlockEntity(transformer);
				h.assertTrue(eastward.pourTarget().equals(h.absolutePos(p(12, 2, 12))),
					"faced east, it should pour east of its middle: " + eastward.pourTarget());
			})
			.thenSucceed();
	}

	/** A block where the furnace leaves room, over its vessel, keeps it from assembling; cleared, it assembles. */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 80)
	public static void anArcFurnaceWaitsForRoomOverItsVessel(GameTestHelper h) {
		Blueprint blueprint = ArcFurnaceLayout.BLUEPRINT;
		BlockPos origin = p(5, 2, 5), stone = origin.offset(1, 3, 1);
		blueprint.lay(h.getLevel(), h.absolutePos(origin), Direction.NORTH);
		h.setBlock(stone, Blocks.STONE);
		h.runAfterDelay(25, () -> {
			h.assertTrue(h.getBlockState(core(origin)).is(ModBlocks.ARC_FURNACE_CORE.get()),
				"stone over its vessel should keep it from assembling");
			Blueprint.Plan plan = AssemblyTests.plan(h, blueprint, core(origin));
			h.assertTrue(plan.missing().isEmpty() && plan.blocked() == 1,
				"it should need nothing but room: " + plan.missing() + ", " + plan.blocked());
			h.setBlock(stone, Blocks.AIR);
			h.runAfterDelay(25, () -> {
				assertWhole(h, origin, Direction.NORTH);
				h.succeed();
			});
		});
	}

	/**
	 * Any block broken out of the furnace drops what was built into its place, as its block or tool lets it, and the
	 * rest turns back into its transformer, deck, girders and casing: a deck block for a player with a pickaxe, a casing
	 * for anything else, as a drill or an explosion, into the hand of a player who wrenches it, and nothing by hand.
	 * Broken where nothing was built, in the middle of its vessel, the transformer comes out with it, so it doesn't
	 * just assemble again. What it held spills.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 20)
	public static void anArcFurnaceComesApartIntoWhatItWasBuiltFrom(GameTestHelper h) {
		BlockPos picked = p(0, 2, 1), drilled = p(4, 2, 1), byHand = p(8, 2, 1), wrenched = p(12, 2, 1),
			hollow = p(4, 2, 9);
		for (BlockPos origin : new BlockPos[] { picked, drilled, byHand, wrenched, hollow })
			build(h, origin);
		load(h, picked, ElectrolysisTests.electrode(), ModItems.TITANIUM_SPONGE.asStack(3));
		Item deck = AllBlocks.INDUSTRIAL_IRON_BLOCK.get().asItem(), girder = AllBlocks.METAL_GIRDER.get().asItem(),
			casing = AllBlocks.COPPER_CASING.get().asItem();

		TestPlayer player = GT.player(h, p(7, 2, 8));
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_PICKAXE));
		// a corner of its deck, with a pickaxe
		player.gameMode.destroyBlock(h.absolutePos(picked));
		// the casing at the front of its vessel, by anything else
		BlockPos front = drilled.offset(1, 1, 0);
		h.getLevel().destroyBlock(h.absolutePos(front), true);
		// a corner of its gantry, by hand
		player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
		BlockPos gantry = byHand.offset(0, 3, 0);
		player.gameMode.destroyBlock(h.absolutePos(gantry));
		// the front of its deck, sneaking with a wrench
		TestPlayer fitter = GT.player(h, p(13, 2, 6));
		fitter.setItemInHand(InteractionHand.MAIN_HAND, AllItems.WRENCH.asStack());
		BlockPos wrenchAt = h.absolutePos(wrenched.offset(1, 0, 0));
		BlockState wrenchState = h.getLevel().getBlockState(wrenchAt);
		((IWrenchable) wrenchState.getBlock()).onSneakWrenched(wrenchState, new UseOnContext(fitter,
			InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(wrenchAt).add(0, 0.5, 0), Direction.UP,
				wrenchAt, false)));
		// the middle of its vessel, where nothing was built: the transformer comes out with it
		BlockPos vessel = hollow.offset(1, 1, 1);
		h.getLevel().destroyBlock(h.absolutePos(vessel), true);

		h.runAfterDelay(1, () -> {
			Blueprint blueprint = ArcFurnaceLayout.BLUEPRINT;
			AssemblyTests.assertTakenApart(h, blueprint, core(picked), Direction.NORTH, picked);
			AssemblyTests.assertTakenApart(h, blueprint, core(drilled), Direction.NORTH, front);
			AssemblyTests.assertTakenApart(h, blueprint, core(byHand), Direction.NORTH, gantry);
			AssemblyTests.assertTakenApart(h, blueprint, core(wrenched), Direction.NORTH, wrenched.offset(1, 0, 0));
			AssemblyTests.assertTakenApart(h, blueprint, core(hollow), Direction.NORTH, vessel, core(hollow));
			Item furnace = ModBlocks.ARC_FURNACE_ITEM.get();
			for (BlockPos origin : new BlockPos[] { picked, drilled, byHand, wrenched })
				h.assertTrue(loose(h, origin, furnace) == 0, "coming apart it shouldn't drop its item");
			h.assertTrue(loose(h, picked, deck) == 1, "broken at a corner with a pickaxe it should drop the deck block: "
				+ loose(h, picked, deck));
			h.assertTrue(loose(h, drilled, casing) == 1, "broken by anything else it should drop the casing: "
				+ loose(h, drilled, casing));
			h.assertTrue(loose(h, byHand, girder) == 0, "broken by hand it shouldn't drop");
			h.assertTrue(loose(h, wrenched, deck) == 0 && GT.count(fitter, deck) == 1,
				"wrenched, the deck block should go into the wrencher's hands: " + GT.count(fitter, deck));
			h.assertTrue(loose(h, hollow, furnace) == 1
				&& loose(h, hollow, deck) + loose(h, hollow, girder) + loose(h, hollow, casing) == 0,
				"broken where nothing was built, it should drop its item, the transformer, and nothing else: "
					+ loose(h, hollow, furnace));
			h.assertTrue(loose(h, picked, ModItems.CARBON_ELECTRODE.get()) == 1
				&& loose(h, picked, ModItems.TITANIUM_SPONGE.get()) == 3, "what it held should spill");
			h.succeed();
		});
	}

	/**
	 * Every block of the furnace is the furnace: funnels put electrodes and sponge in through any of them and hoppers
	 * take what it made out, pipes reach its argon and jacket from their sides (not from above or below), a hand takes
	 * out what it holds, goggles read it, and a Heat Sink or Water Cooler bolted to any of them cools it.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 20)
	public static void anArcFurnaceIsReachedFromAnyOfItsBlocks(GameTestHelper h) {
		BlockPos origin = p(4, 2, 4);
		ArcFurnaceBlockEntity furnace = build(h, origin);
		BlockPos deckCorner = origin, gantryCorner = origin.offset(0, 3, 0), vessel = origin.offset(1, 1, 1);

		ItemStack electrodes = ModItems.CARBON_ELECTRODE.asStack(4);
		ItemStack rest = ItemHandlerHelper.insertItem(items(h, deckCorner, Direction.UP), electrodes, false);
		h.assertTrue(furnace.hasElectrodes() && rest.getCount() == 1,
			"three electrodes should go into its three clamps through a corner of its deck, one left: " + rest);
		ItemHandlerHelper.insertItem(items(h, gantryCorner, Direction.WEST), ModItems.TITANIUM_SPONGE.asStack(5), false);
		h.assertTrue(furnace.charge().getCount() == 5, "sponge should go into its vessel through its gantry: "
			+ furnace.charge());

		CompoundTag tag = furnace.saveWithoutMetadata();
		tag.put("Made", ModItems.TITANIUM_INGOT.asStack(2).save(new CompoundTag()));
		furnace.load(tag);
		ItemStack out = items(h, origin.offset(2, 0, 2), Direction.DOWN).extractItem(4, 64, false);
		h.assertTrue(out.is(ModItems.TITANIUM_INGOT.get()) && out.getCount() == 2 && furnace.made().isEmpty(),
			"a hopper under any block should take out what it made: " + out);
		h.assertTrue(items(h, vessel, Direction.DOWN).extractItem(3, 64, false).isEmpty(),
			"nor anything but what it made");

		IFluidHandler side = h.getBlockEntity(gantryCorner).getCapability(ForgeCapabilities.FLUID_HANDLER,
			Direction.NORTH).orElseThrow(IllegalStateException::new);
		h.assertTrue(side.fill(CoolingTests.water(500), FluidAction.EXECUTE) == 500
			&& side.fill(Chemical.ARGON.stack(100), FluidAction.EXECUTE) == 100,
			"a pipe on the side of any block should fill its jacket and its argon");
		h.assertTrue(furnace.jacket().feed.getFluidAmount() == 500 && furnace.argon().getAmount() == 100,
			"the core should hold them: " + furnace.jacket().feed.getFluidAmount() + " mB of water and "
				+ furnace.argon().getAmount() + " mB of argon");
		h.assertFalse(h.getBlockEntity(deckCorner).getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.UP)
			.isPresent(), "nothing should pipe into it from above or below");

		TestPlayer player = GT.player(h, p(5, 2, 2));
		GT.click(h, player, origin.offset(1, 0, 0), Direction.UP, 0, ItemStack.EMPTY);
		h.assertTrue(GT.count(player, ModItems.TITANIUM_SPONGE.get()) == 5 && furnace.charge().isEmpty(),
			"an empty hand on its deck should take out the sponge: " + GT.count(player, ModItems.TITANIUM_SPONGE.get()));

		List<Component> lines = new ArrayList<>();
		h.assertTrue(((IHaveGoggleInformation) h.getBlockEntity(gantryCorner)).addToGoggleTooltip(lines, false)
			&& Keys.of(lines).contains("[block.mcremix.arc_furnace]"), "goggles should read it from any block: "
				+ Keys.of(lines));

		h.assertTrue(HeatSinkBlockEntity.deviceAt(h.getLevel(), h.absolutePos(deckCorner)) == furnace.thermal()
			&& furnace.thermal() != null, "a heat sink on any block should cool the core");
		h.assertTrue(CoolingTests.cooler(h, origin.offset(-1, 1, 1), Direction.EAST).device() == furnace.thermal(),
			"so should a water cooler bolted to its side");
		h.succeed();
	}

	// ------------------------------------------------------------------------------------------------ melting

	/**
	 * A furnace with three electrodes and sponge, wired across 16 V (64 A, about 1 kW) with water piped into its
	 * jacket, melts the sponge, lit white, its vessel held well under overheating and the water coming back warm; its
	 * three electrodes wear alike. With nothing left to melt it lifts its electrodes and tips, the arc out, and pours
	 * the ingot onto the depot under its spout. One across 8 V is too weak an arc to melt anything, and one whose jacket
	 * is dry heats up far faster.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 400)
	public static void anArcFurnaceMeltsSpongeAndPoursItOntoADepot(GameTestHelper h) {
		BlockPos cooled = p(1, 2, 4), weak = p(6, 2, 4), dry = p(11, 2, 4);
		ArcFurnaceBlockEntity furnace = build(h, cooled), tooWeak = build(h, weak), uncooled = build(h, dry);
		h.setBlock(spout(cooled), AllBlocks.DEPOT.getDefaultState());
		load(h, cooled, three());
		load(h, cooled, ModItems.TITANIUM_SPONGE.asStack(1));
		// most of the way through melting it
		CompoundTag tag = furnace.saveWithoutMetadata();
		tag.putDouble("Energy", 12000);
		furnace.load(tag);
		int[] warm = jacketed(h, furnace);
		powered(h, p(4, 2, 8), cooled, 16);

		for (BlockPos origin : new BlockPos[] { weak, dry }) {
			load(h, origin, three());
			load(h, origin, ModItems.TITANIUM_SPONGE.asStack(4));
		}
		jacketed(h, tooWeak);
		powered(h, p(9, 2, 8), weak, 8);
		powered(h, p(14, 2, 8), dry, 16);

		boolean[] pouredDark = { false, false };
		h.onEachTick(() -> {
			// a tick after it starts, once its circuit has heard
			if (furnace.pour() >= 1) {
				pouredDark[0] = true;
				pouredDark[1] |= furnace.status() != ArcFurnaceBlockEntity.Status.POURING || furnace.amps() > 0;
			}
		});
		h.runAtTickTime(60, () -> {
			h.assertTrue(furnace.status() == ArcFurnaceBlockEntity.Status.WORKING,
				"the cooled furnace should be melting, but is " + furnace.status() + " at " + furnace.watts() + " W");
			h.assertTrue(h.getBlockState(core(cooled)).getValue(ArcFurnaceBlock.LIT)
				&& h.getBlockState(cooled.offset(1, 1, 1)).getValue(ArcFurnaceBlock.LIT),
				"its transformer and vessel should light while it melts");
			h.assertTrue(furnace.watts() > 800 && furnace.watts() < 1100, "16 V across a quarter ohm should be about "
				+ "1 kW, less what the wires drop, not " + furnace.watts() + " W");
			h.assertTrue(tooWeak.status() == ArcFurnaceBlockEntity.Status.TOO_WEAK && tooWeak.progress() == 0,
				"8 V should be too weak an arc to melt anything, but it is " + tooWeak.status() + " at "
					+ tooWeak.watts() + " W");
		});
		h.runAtTickTime(170, () -> {
			float cool = temperature(h, cooled), unc = temperature(h, dry);
			McRemix.LOGGER.info("[gametest] arc furnaces at about 1 kW after 8 s: jacketed {} °C, dry {} °C", cool, unc);
			h.assertTrue(cool < 100, "its jacket should hold the vessel well under overheating, it is at " + cool);
			h.assertTrue(unc > cool + 40, "with its jacket dry it should be far hotter, at " + unc + " against " + cool);
			h.assertTrue(warm[0] > 0, "the jacket should give back warm water");
			// before it overheats
			h.setBlock(core(dry), Blocks.AIR);
			h.setBlock(p(14, 2, 8), Blocks.AIR);
		});
		h.succeedWhen(() -> {
			h.assertTrue(h.getBlockState(dry).is(AllBlocks.INDUSTRIAL_IRON_BLOCK.get()),
				"waiting for the dry furnace to come apart");
			DepotBlockEntity depot = (DepotBlockEntity) h.getBlockEntity(spout(cooled));
			h.assertTrue(depot.getHeldItem().is(ModItems.TITANIUM_INGOT.get()), "the ingot should be poured onto the "
				+ "depot: " + depot.getHeldItem() + ", " + furnace.status() + ", made " + furnace.made() + ", "
				+ Math.round(100 * furnace.progress()) + "% through");
			h.assertTrue(furnace.made().isEmpty() && furnace.pour() < 0, "once poured it should tip back");
			h.assertTrue(pouredDark[0] && !pouredDark[1], "the arc should be out while it pours");
			float a = CarbonElectrodeItem.wear(furnace.electrode(0)), b = CarbonElectrodeItem.wear(furnace.electrode(1)),
				c = CarbonElectrodeItem.wear(furnace.electrode(2));
			h.assertTrue(a > 0 && Math.abs(a - b) < 1e-6 && Math.abs(a - c) < 1e-6,
				"all three electrodes should wear alike, wore " + a + ", " + b + " and " + c);
		});
	}

	/**
	 * A furnace that has made all it holds stops and keeps it while nothing stands under its spout; a chest set there
	 * takes the pour, and it melts on.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 300)
	public static void aFullArcFurnaceWaitsForSomethingUnderItsSpout(GameTestHelper h) {
		BlockPos origin = p(3, 2, 4);
		ArcFurnaceBlockEntity furnace = build(h, origin);
		load(h, origin, three());
		load(h, origin, ModItems.TITANIUM_SPONGE.asStack(2));
		CompoundTag tag = furnace.saveWithoutMetadata();
		tag.put("Made", ModItems.TITANIUM_INGOT.asStack(ArcFurnaceBlockEntity.HOLDS).save(new CompoundTag()));
		furnace.load(tag);
		jacketed(h, furnace);
		powered(h, p(7, 2, 8), origin, 16);
		h.runAtTickTime(40, () -> {
			h.assertTrue(furnace.status() == ArcFurnaceBlockEntity.Status.FULL && furnace.pour() < 0
				&& furnace.made().getCount() == ArcFurnaceBlockEntity.HOLDS,
				"full with nothing under its spout it should wait, keeping what it made: " + furnace.status() + ", "
					+ furnace.made());
			h.setBlock(spout(origin), Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.SOUTH));
		});
		h.succeedWhen(() -> {
			Container chest = (Container) h.getBlockEntity(spout(origin));
			h.assertTrue(chest != null && chest.countItem(ModItems.TITANIUM_INGOT.get()) == ArcFurnaceBlockEntity.HOLDS,
				"the chest should take all it made: " + (chest == null ? 0 : chest.countItem(ModItems.TITANIUM_INGOT.get())));
			h.assertTrue(furnace.status() == ArcFurnaceBlockEntity.Status.WORKING,
				"then it should melt on, but is " + furnace.status());
		});
	}

	/** A furnace whose electrode burns out stops until a new one goes in. */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 200)
	public static void anArcFurnaceStopsWhenAnElectrodeBurnsOut(GameTestHelper h) {
		BlockPos origin = p(3, 2, 4);
		ArcFurnaceBlockEntity furnace = build(h, origin);
		ItemStack worn = ElectrolysisTests.electrode();
		CarbonElectrodeItem.setWear(worn, 0.9999f);
		load(h, origin, worn, ElectrolysisTests.electrode(), ElectrolysisTests.electrode(),
			ModItems.TITANIUM_SPONGE.asStack(4));
		jacketed(h, furnace);
		powered(h, p(7, 2, 8), origin, 16);
		h.succeedWhen(() -> {
			h.assertTrue(furnace.electrode(0).isEmpty(), "the worn electrode should burn out");
			h.assertTrue(furnace.status() == ArcFurnaceBlockEntity.Status.NO_ELECTRODES && furnace.amps() == 0,
				"with an electrode gone it should stop, but is " + furnace.status() + " at " + furnace.amps() + " A");
			h.assertFalse(h.getBlockState(core(origin)).getValue(ArcFurnaceBlock.LIT), "it should go dark");
		});
	}

	// ------------------------------------------------------------------------------------------------ looks

	/**
	 * Its copper weathers as one (Taran, 0.23.0): only its core takes random ticks, so the whole weathers as fast as one
	 * block, and every block takes the core's patina; honeycomb on any block waxes the lot, and an axe scrapes it.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 20)
	public static void anArcFurnaceWeathersAsOne(GameTestHelper h) {
		BlockPos origin = p(4, 2, 4), coreAt = core(origin);
		build(h, origin);
		h.assertTrue(h.getBlockState(coreAt).isRandomlyTicking(), "its core should weather");
		h.assertFalse(h.getBlockState(origin).isRandomlyTicking(), "its other blocks shouldn't take random ticks");
		RandomSource random = RandomSource.create(5);
		for (int tick = 0; tick < 200; tick++)
			h.getBlockState(coreAt).randomTick(h.getLevel(), h.absolutePos(coreAt), random);
		Patina weathered = PatinaTests.patina(h, coreAt);
		h.assertTrue(weathered.stage().ordinal() == Weathering.finalStage(h.getLevel(), h.absolutePos(coreAt))
			&& weathered != Patina.NONE, "its core should weather to its final stage, but is " + weathered);
		assertPatina(h, origin, weathered);

		BlockPos deck = origin.offset(1, 0, 2);
		Items.HONEYCOMB.useOn(PatinaTests.use(h, deck, new ItemStack(Items.HONEYCOMB)));
		assertPatina(h, origin, weathered.withWax(true));
		Items.IRON_AXE.useOn(PatinaTests.use(h, origin.offset(2, 3, 0), new ItemStack(Items.IRON_AXE)));
		assertPatina(h, origin, weathered);
		h.succeed();
	}

	static void assertPatina(GameTestHelper h, BlockPos origin, Patina patina) {
		for (int part = 0; part < ArcFurnaceLayout.PARTS; part++) {
			BlockPos at = part(origin, part, Direction.NORTH);
			h.assertTrue(PatinaTests.patina(h, at) == patina, "every block should be " + patina + ", but part " + part
				+ " is " + PatinaTests.patina(h, at));
		}
	}
}
