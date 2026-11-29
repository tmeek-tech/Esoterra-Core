package com.mcremix.gametest;

import static com.mcremix.gametest.GT.p;

import java.util.ArrayList;
import java.util.List;

import com.mcremix.McRemix;
import com.mcremix.arcfurnace.ArcFurnaceBlock;
import com.mcremix.arcfurnace.ArcFurnaceBlockEntity;
import com.mcremix.arcfurnace.ArcFurnaceItem;
import com.mcremix.arcfurnace.ArcFurnaceLayout;
import com.mcremix.arcfurnace.ArcFurnacePartBlock;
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
 * and four tall, set down whole, broken whole, reached from any of its blocks, melting with three electrodes cooled by
 * its own water jacket, and pouring what it made out of its spout.
 */
@GameTestHolder(McRemix.ID)
@PrefixGameTestTemplate(false)
public class ArcFurnaceTests {

	/** A whole furnace facing north, its lowest north-west corner at {@code origin}, as a structure sets it down. */
	static ArcFurnaceBlockEntity build(GameTestHelper h, BlockPos origin) {
		return build(h, origin, Direction.NORTH);
	}

	static ArcFurnaceBlockEntity build(GameTestHelper h, BlockPos origin, Direction facing) {
		BlockPos core = ArcFurnaceItem.build(h.getLevel(), h.absolutePos(origin), facing);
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

	// ------------------------------------------------------------------------------------------------ whole

	/**
	 * Its item sets the whole furnace down round where it was put, its spout towards whoever put it there, any way they
	 * face; a block where any of it would go keeps it out, is named, and the item isn't used up.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 20)
	public static void anArcFurnaceIsSetDownWholeFacingWhoeverSetsItDown(GameTestHelper h) {
		// looking south, so it faces north, back towards them
		TestPlayer player = GT.player(h, p(3, 2, 1));
		ItemStack item = ModBlocks.ARC_FURNACE.asStack(2);
		GT.click(h, player, p(3, 1, 5), Direction.UP, 1, item);
		BlockPos north = p(2, 2, 4);
		assertWhole(h, north, Direction.NORTH);
		h.assertTrue(item.getCount() == 1, "setting it down should use up one item, " + item.getCount() + " left");
		ArcFurnaceBlockEntity furnace = (ArcFurnaceBlockEntity) h.getBlockEntity(core(north));
		h.assertTrue(furnace.pourTarget().equals(h.absolutePos(p(3, 2, 3))),
			"it should pour in front of its middle, towards them: " + furnace.pourTarget());

		// looking west, so it faces east; its core turns with it, to the back of its south side
		TestPlayer east = GT.player(h, p(14, 2, 12));
		east.setYRot(90);
		ItemStack turned = ModBlocks.ARC_FURNACE.asStack();
		GT.click(h, east, p(10, 1, 12), Direction.UP, 1, turned);
		BlockPos facingEast = p(9, 2, 11);
		assertWhole(h, facingEast, Direction.EAST);
		h.assertTrue(part(facingEast, ArcFurnaceLayout.CORE, Direction.EAST).equals(p(9, 5, 13)),
			"faced east, its core should be at the back of its south side");
		ArcFurnaceBlockEntity eastward = (ArcFurnaceBlockEntity) h.getBlockEntity(p(9, 5, 13));
		h.assertTrue(eastward.pourTarget().equals(h.absolutePos(p(12, 2, 12))),
			"faced east, it should pour east of its middle: " + eastward.pourTarget());

		// a block where its transformer would go keeps it out
		BlockPos inTheWay = p(4, 5, 12);
		h.setBlock(inTheWay, Blocks.STONE);
		TestPlayer blocked = GT.player(h, p(3, 2, 9));
		ItemStack kept = ModBlocks.ARC_FURNACE.asStack();
		GT.click(h, blocked, p(3, 1, 11), Direction.UP, 1, kept);
		h.assertBlockNotPresent(ModBlocks.ARC_FURNACE_PART.get(), p(3, 2, 11));
		h.assertTrue(kept.getCount() == 1, "a furnace that didn't go down shouldn't be used up");
		BlockPos abs = h.absolutePos(inTheWay);
		String named = abs.getX() + " " + abs.getY() + " " + abs.getZ();
		List<String> said = blocked.actionBar.stream().map(Keys::of).toList();
		h.assertTrue(said.stream().anyMatch(m -> m.startsWith("[mcremix.arc_furnace.no_room]") && m.contains(named)),
			"it should say what is in the way: " + said);
		h.succeed();
	}

	/**
	 * Any block broken breaks the whole furnace, which drops once: from its core for a player with a pickaxe, from the
	 * block itself when something else breaks it, as a drill or an explosion does, into the hand of a player who
	 * wrenches it, and not at all by hand. What it held spills.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 20)
	public static void anArcFurnaceBreaksWholeAndDropsOnce(GameTestHelper h) {
		BlockPos picked = p(0, 2, 1), drilled = p(4, 2, 1), byHand = p(8, 2, 1), wrenched = p(12, 2, 1);
		for (BlockPos origin : new BlockPos[] { picked, drilled, byHand, wrenched })
			build(h, origin);
		load(h, picked, ElectrolysisTests.electrode(), ModItems.TITANIUM_SPONGE.asStack(3));
		Item furnace = ModBlocks.ARC_FURNACE.get().asItem();

		TestPlayer player = GT.player(h, p(7, 2, 8));
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_PICKAXE));
		// a corner of its deck, with a pickaxe
		player.gameMode.destroyBlock(h.absolutePos(picked));
		// the middle of its vessel, by anything else
		h.getLevel().destroyBlock(h.absolutePos(drilled.offset(1, 1, 1)), true);
		// a corner of its gantry, by hand
		player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
		player.gameMode.destroyBlock(h.absolutePos(byHand.offset(0, 3, 0)));
		// the front of its deck, sneaking with a wrench
		TestPlayer fitter = GT.player(h, p(13, 2, 6));
		fitter.setItemInHand(InteractionHand.MAIN_HAND, AllItems.WRENCH.asStack());
		BlockPos wrenchAt = h.absolutePos(wrenched.offset(1, 0, 0));
		BlockState wrenchState = h.getLevel().getBlockState(wrenchAt);
		((IWrenchable) wrenchState.getBlock()).onSneakWrenched(wrenchState, new UseOnContext(fitter,
			InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(wrenchAt).add(0, 0.5, 0), Direction.UP,
				wrenchAt, false)));

		h.runAfterDelay(1, () -> {
			for (BlockPos origin : new BlockPos[] { picked, drilled, byHand, wrenched })
				assertGone(h, origin);
			h.assertTrue(loose(h, picked, furnace) == 1, "broken at a corner with a pickaxe it should drop once: "
				+ loose(h, picked, furnace));
			h.assertTrue(loose(h, drilled, furnace) == 1, "broken by anything else it should drop once: "
				+ loose(h, drilled, furnace));
			h.assertTrue(loose(h, byHand, furnace) == 0, "broken by hand it shouldn't drop");
			h.assertTrue(loose(h, wrenched, furnace) == 0 && GT.count(fitter, furnace) == 1,
				"wrenched, it should go into the wrencher's hands once: " + GT.count(fitter, furnace));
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
			h.assertTrue(h.getBlockState(dry).isAir(), "waiting for the dry furnace to be taken away whole");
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
