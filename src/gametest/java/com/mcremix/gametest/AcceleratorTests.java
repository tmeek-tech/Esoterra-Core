package com.mcremix.gametest;

import static com.mcremix.gametest.ColumnTests.holds;
import static com.mcremix.gametest.ColumnTests.of;
import static com.mcremix.gametest.GT.p;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonSyntaxException;
import com.mcremix.McRemix;
import com.mcremix.accelerator.AcceleratingRecipe;
import com.mcremix.accelerator.AtomTrapBlock;
import com.mcremix.accelerator.AtomTrapBlockEntity;
import com.mcremix.accelerator.AtomTraps;
import com.mcremix.accelerator.CyclotronBlockEntity;
import com.mcremix.accelerator.CyclotronLayout;
import com.mcremix.accelerator.CyclotronPartBlock;
import com.mcremix.accelerator.CyclotronPartBlockEntity;
import com.mcremix.accelerator.CyclotronParts;
import com.mcremix.accelerator.TargetWheelItem;
import com.mcremix.air.ExpansionValveBlockEntity;
import com.mcremix.air.Liquefying;
import com.mcremix.assembly.Blueprint;
import com.mcremix.element.Element;
import com.mcremix.element.Elements;
import com.mcremix.element.EveryElement;
import com.mcremix.element.PeriodicTable;
import com.mcremix.fluids.Chemical;
import com.mcremix.lab.FlaskItem;
import com.mcremix.radiation.Radioactivity;
import com.mcremix.registry.ModAccelerator;
import com.mcremix.registry.ModFluids;
import com.mcremix.registry.ModRecipes;
import com.mojang.authlib.GameProfile;

import net.minecraft.advancements.Advancement;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.RepairItemRecipe;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * The accelerator and the Atom Trap (0.134.0, the element goal's last stage, cards 129 to 141). A cyclotron is a 5x5x3
 * magnet formed when its last block goes in, of copper coils or superconducting ones, and comes apart into its blocks
 * and what it held. Its RF resonator draws 2 kW for a light beam and 6 kW for a heavy one, copper coils 6 kW more,
 * taking it as a power supply does up to 50 A; copper coils can't bend calcium and heavier, and superconducting ones
 * only bend anything cold, a cryostat of liquid helium boiling a millibucket every five seconds and giving the helium
 * back. Each pair of beam and target makes an atom every so many minutes of beam, its numbers adding up, caught in an
 * empty Atom Trap and pushed out of the port; the target wheel wears bare in about six hours; the target chamber
 * gives off a strong radiation while the beam runs. Traps stand or hang as lanterns, and drop as they were. Holding all
 * 118 elements earns Every Element, once. Liquid helium is made as liquid hydrogen is, chilled by liquid hydrogen.
 */
@GameTestHolder(McRemix.ID)
@PrefixGameTestTemplate(false)
public class AcceleratorTests {

	// ------------------------------------------------------------------------------------------------ helpers

	/** Where a part of the cyclotron whose lowest north-west corner is at {@code origin} is, faced {@code facing}. */
	static BlockPos cell(BlockPos origin, int part, Direction facing) {
		return origin.offset(CyclotronLayout.offset(part, facing));
	}

	/** A whole cyclotron, formed, as a structure sets it down. */
	static CyclotronBlockEntity build(GameTestHelper h, BlockPos origin, Direction facing, boolean superconducting) {
		BlockPos core = CyclotronParts.build(h.getLevel(), h.absolutePos(origin), facing, superconducting);
		return (CyclotronBlockEntity) h.getLevel().getBlockEntity(core);
	}

	/** Things put in as a funnel or chute puts them in, through the part at {@code rel}. */
	static void load(GameTestHelper h, BlockPos rel, ItemStack... stacks) {
		IItemHandler slots = h.getBlockEntity(rel).getCapability(ForgeCapabilities.ITEM_HANDLER, Direction.UP)
			.orElseThrow(IllegalStateException::new);
		for (ItemStack stack : stacks) {
			ItemStack rest = ItemHandlerHelper.insertItem(slots, stack.copy(), false);
			if (!rest.isEmpty())
				throw new IllegalStateException(stack + " should go in, " + rest + " didn't");
		}
	}

	static IItemHandler slots(GameTestHelper h, BlockPos rel) {
		return h.getBlockEntity(rel).getCapability(ForgeCapabilities.ITEM_HANDLER, Direction.UP)
			.orElseThrow(IllegalStateException::new);
	}

	/** A source of {@code volts}, wired across the resonator's terminals. */
	static void powered(GameTestHelper h, BlockPos source, BlockPos origin, Direction facing, float volts) {
		ElectrolysisTests.source(h, source, volts);
		ElectrolysisTests.wireUp(h, source, cell(origin, CyclotronLayout.CORE, facing));
	}

	static ItemStack wheel(String element) {
		return new ItemStack(ModAccelerator.WHEELS.get(element).get());
	}

	static ItemStack trap(String element) {
		return new ItemStack(ModAccelerator.TRAPS.get(element).get());
	}

	static ItemStack emptyTraps(int count) {
		return new ItemStack(ModAccelerator.ATOM_TRAP.get(), count);
	}

	static ItemStack item(String id, int count) {
		Item item = ForgeRegistries.ITEMS.getValue(McRemix.asResource(id));
		if (item == null || item == Items.AIR)
			throw new IllegalStateException("no item " + id);
		return new ItemStack(item, count);
	}

	/** Sets numbers in the cyclotron's saved state, as if it had run that far. */
	static void set(CyclotronBlockEntity be, java.util.function.Consumer<CompoundTag> change) {
		CompoundTag tag = be.saveWithoutMetadata();
		change.accept(tag);
		be.load(tag);
	}

	/** What lies loose within {@code reach} of {@code rel}, taken up. */
	static List<ItemStack> pickUp(GameTestHelper h, BlockPos rel, double reach) {
		List<ItemStack> found = new ArrayList<>();
		for (ItemEntity item : h.getLevel().getEntitiesOfClass(ItemEntity.class,
			new AABB(h.absolutePos(rel)).inflate(reach))) {
			found.add(item.getItem().copy());
			item.discard();
		}
		return found;
	}

	static int count(List<ItemStack> stacks, Item item) {
		return stacks.stream().filter(s -> s.is(item)).mapToInt(ItemStack::getCount).sum();
	}

	static int count(List<ItemStack> stacks, ItemStack like) {
		return stacks.stream().filter(s -> ItemStack.isSameItemSameTags(s, like)).mapToInt(ItemStack::getCount).sum();
	}

	// ------------------------------------------------------------------------------------------------ forming

	/**
	 * Laid block by block, a copper cyclotron forms facing north when its RF resonator goes in last, and a
	 * superconducting one faced east when its last coil does: the target chamber, ion source and resonator fit only one
	 * way round, so it faces the way it was built.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 20)
	public static void aCyclotronFormsWhenItsLastBlockGoesIn(GameTestHelper h) {
		BlockPos north = p(1, 2, 2), east = p(9, 2, 9);
		int lastCoil = CyclotronLayout.part(1, 0, 1);
		CyclotronLayout.COPPER.lay(h.getLevel(), h.absolutePos(north), Direction.NORTH, CyclotronLayout.CORE);
		CyclotronLayout.SUPERCONDUCTING.lay(h.getLevel(), h.absolutePos(east), Direction.EAST, lastCoil);
		TestPlayer player = GT.player(h, p(8, 2, 1));
		AssemblyTests.place(h, player, cell(north, CyclotronLayout.CORE, Direction.NORTH),
			ModAccelerator.RF_RESONATOR.get());
		AssemblyTests.place(h, player, cell(east, lastCoil, Direction.EAST),
			ModAccelerator.SUPERCONDUCTING_MAGNET_COIL.get());
		h.runAfterDelay(2, () -> {
			AssemblyTests.assertFormed(h, CyclotronLayout.COPPER, north, Direction.NORTH);
			AssemblyTests.assertFormed(h, CyclotronLayout.SUPERCONDUCTING, east, Direction.EAST);
			CyclotronBlockEntity copper = (CyclotronBlockEntity) h.getBlockEntity(
				cell(north, CyclotronLayout.CORE, Direction.NORTH));
			BlockPos eastCore = cell(east, CyclotronLayout.CORE, Direction.EAST);
			h.assertTrue(eastCore.equals(p(11, 3, 9)), "faced east, its resonator should be on its north side: " + eastCore);
			CyclotronBlockEntity cold = (CyclotronBlockEntity) h.getBlockEntity(eastCore);
			h.assertTrue(!copper.superconducting() && cold.superconducting(), "one copper, one superconducting");
			h.assertTrue(copper.port().equals(h.absolutePos(p(3, 3, 1))),
				"the copper one's port should be in front of its target chamber, north: " + copper.port());
			h.assertTrue(cold.port().equals(h.absolutePos(p(14, 3, 11))),
				"the east one's port should be east of its target chamber: " + cold.port());
			h.succeed();
		});
	}

	/**
	 * Broken at its resonator, a cyclotron turns back into the blocks it was built of and drops the resonator, its
	 * wheel and its traps; broken at a coil, it drops the coil, and what it held comes out of the resonator.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 20)
	public static void aCyclotronComesApartIntoItsBlocksAndWhatItHeld(GameTestHelper h) {
		BlockPos a = p(1, 2, 1), b = p(9, 2, 9);
		for (BlockPos origin : List.of(a, b)) {
			build(h, origin, Direction.NORTH, false);
			load(h, cell(origin, CyclotronLayout.TARGET, Direction.NORTH), wheel("bismuth"), emptyTraps(4));
		}
		ItemStack pickaxe = new ItemStack(Items.IRON_PICKAXE);
		List<ItemStack> fromCore = GT.breakWith(h, cell(a, CyclotronLayout.CORE, Direction.NORTH), pickaxe.copy());
		h.assertTrue(count(fromCore, ModAccelerator.RF_RESONATOR.get().asItem()) == 1
			&& count(fromCore, wheel("bismuth")) == 1 && count(fromCore, ModAccelerator.ATOM_TRAP.get().asItem()) == 4,
			"its resonator, wheel and four traps should drop: " + fromCore);
		int coil = CyclotronLayout.part(1, 0, 1);
		List<ItemStack> fromCoil = GT.breakWith(h, cell(b, coil, Direction.NORTH), pickaxe.copy());
		fromCoil.addAll(pickUp(h, b.offset(2, 1, 2), 4));
		h.assertTrue(count(fromCoil, ModAccelerator.COPPER_MAGNET_COIL.get().asItem()) == 1
			&& count(fromCoil, wheel("bismuth")) == 1 && count(fromCoil, ModAccelerator.ATOM_TRAP.get().asItem()) == 4,
			"its coil should drop, and what it held: " + fromCoil);
		for (BlockPos origin : List.of(a, b)) {
			int gone = origin == a ? CyclotronLayout.CORE : coil;
			for (int part = 0; part < CyclotronLayout.PARTS; part++) {
				BlockState there = h.getBlockState(cell(origin, part, Direction.NORTH));
				BlockState built = part == gone ? Blocks.AIR.defaultBlockState()
					: CyclotronLayout.COPPER.unformedState(part);
				h.assertTrue(there.getBlock() == built.getBlock(), "part " + part + " should be " + built + " again, is "
					+ there);
			}
		}
		h.succeed();
	}

	// ------------------------------------------------------------------------------------------------ running

	/**
	 * A copper cyclotron fed helium ampoules, with a bismuth wheel and empty traps, wired to 400 V, draws 8 kW (2 for the
	 * resonator, 6 for its coils), lights its target chamber, ion source and viewport, and its target chamber gives off
	 * the beam's radiation. An atom of astatine comes after a minute of beam: a trap filled, and pushed out of the port
	 * into the chest in front of it.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 160)
	public static void aCopperCyclotronMakesAstatineFromHeliumOnBismuth(GameTestHelper h) {
		BlockPos origin = p(5, 2, 6), target = cell(origin, CyclotronLayout.TARGET, Direction.NORTH);
		CyclotronBlockEntity be = build(h, origin, Direction.NORTH, false);
		h.setBlock(p(7, 3, 5), Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.SOUTH));
		h.assertTrue(be.port().equals(h.absolutePos(p(7, 3, 5))), "the chest should stand in its port: " + be.port());
		load(h, target, wheel("bismuth"), emptyTraps(4), item("helium_ampoule", 2));
		h.assertTrue(be.feed().getCount() == 2 && be.traps().getCount() == 4 && !be.wheel().isEmpty(),
			"its wheel, traps and feed should go in through any of its blocks");
		powered(h, p(2, 2, 8), origin, Direction.NORTH, 400);
		h.runAtTickTime(50, () -> {
			h.assertTrue(be.status() == CyclotronBlockEntity.Status.WORKING, "it should run, is " + be.status());
			float need = CyclotronBlockEntity.RF_LIGHT + CyclotronBlockEntity.COPPER_COILS;
			h.assertTrue(be.need() == need && Math.abs(be.watts() - need) < need * 0.05f,
				"it should draw 8 kW, draws " + be.watts() + " W of " + be.need());
			BlockState core = h.getBlockState(cell(origin, CyclotronLayout.CORE, Direction.NORTH));
			h.assertTrue(core.getValue(com.mcremix.accelerator.CyclotronBlock.LIT), "its resonator should glow");
			for (int part : new int[] { CyclotronLayout.TARGET, CyclotronLayout.SOURCE, CyclotronLayout.VIEWPORT })
				h.assertTrue(h.getBlockState(cell(origin, part, Direction.NORTH)).getValue(CyclotronPartBlock.LIT),
					"part " + part + " should glow while the beam runs");
			h.assertTrue(!h.getBlockState(cell(origin, CyclotronLayout.DEE, Direction.NORTH))
				.getValue(CyclotronPartBlock.LIT), "the dee chamber, inside, shows nothing");
			double dose = ((CyclotronPartBlockEntity) h.getBlockEntity(target)).radioactivity();
			h.assertTrue(dose == Radioactivity.of(be.wheel()) + CyclotronBlockEntity.BEAM_DOSE,
				"its target chamber should give off the beam's radiation, gives " + dose);
			h.assertTrue(((CyclotronPartBlockEntity) h.getBlockEntity(cell(origin, CyclotronLayout.DEE,
				Direction.NORTH))).radioactivity() == 0, "and no other block of it");
			h.assertTrue(be.feed().getCount() == 1, "one ampoule should be burning, one waiting: " + be.feed());
			h.assertTrue(be.making().is(ModAccelerator.TRAPS.get("astatine").get()) && be.progress() > 0,
				"it should be making astatine: " + be.making() + " at " + be.progress());
			// a minute of beam, all but a second of it
			set(be, tag -> tag.putInt("Progress", 1200 - 20));
		});
		h.runAtTickTime(100, () -> {
			IItemHandler chest = h.getBlockEntity(p(7, 3, 5)).getCapability(ForgeCapabilities.ITEM_HANDLER)
				.orElseThrow(IllegalStateException::new);
			int caught = 0;
			for (int slot = 0; slot < chest.getSlots(); slot++)
				if (chest.getStackInSlot(slot).is(ModAccelerator.TRAPS.get("astatine").get()))
					caught += chest.getStackInSlot(slot).getCount();
			h.assertTrue(caught == 1, "an atom of astatine should be in the chest, " + caught + " are");
			h.assertTrue(be.traps().getCount() == 3 && be.waiting().isEmpty() && be.progress() < 0.1f,
				"a trap used, none waiting and the next atom begun: " + be.traps() + ", " + be.waiting() + ", "
					+ be.progress());
			h.assertTrue(be.running(), "and it runs on");
			h.succeed();
		});
	}

	/**
	 * At 100 V it can draw no more than 50 A, 5 kW of the 8 it wants, and waits short of power; with no power at all, it
	 * says so.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 80)
	public static void aWeakSupplyLeavesACyclotronShort(GameTestHelper h) {
		BlockPos weak = p(2, 2, 1), none = p(9, 2, 9);
		CyclotronBlockEntity starved = build(h, weak, Direction.NORTH, false);
		CyclotronBlockEntity dark = build(h, none, Direction.NORTH, false);
		for (BlockPos origin : List.of(weak, none))
			load(h, cell(origin, CyclotronLayout.TARGET, Direction.NORTH), wheel("bismuth"), emptyTraps(2),
				item("helium_ampoule", 1));
		powered(h, p(0, 2, 3), weak, Direction.NORTH, 100);
		h.runAtTickTime(60, () -> {
			h.assertTrue(starved.status() == CyclotronBlockEntity.Status.TOO_WEAK,
				"at 100 V it should wait on more power, is " + starved.status() + " at " + starved.watts() + " W");
			h.assertTrue(starved.watts() > 4000 && starved.watts() < 5200,
				"drawing its most, 50 A, about 5 kW: " + starved.watts());
			h.assertTrue(dark.status() == CyclotronBlockEntity.Status.NO_POWER, "unwired, it has none: " + dark.status());
			h.assertTrue(starved.progress() == 0 && starved.feed().getCount() == 1, "and neither burns its feed");
			h.succeed();
		});
	}

	/**
	 * Copper coils can't bend a calcium beam round; superconducting ones can, but only cold: dry, they wait on liquid
	 * helium. Cold, the resonator alone draws 6 kW for the heavy beam. The cryostat boils a millibucket every five
	 * seconds, running or not, and gives the helium back for a pump; a copper cyclotron takes no liquid helium at all.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 240)
	public static void heavyBeamsNeedColdSuperconductingCoils(GameTestHelper h) {
		BlockPos copperAt = p(2, 2, 1), coldAt = p(9, 2, 9);
		CyclotronBlockEntity copper = build(h, copperAt, Direction.NORTH, false);
		CyclotronBlockEntity cold = build(h, coldAt, Direction.NORTH, true);
		for (BlockPos origin : List.of(copperAt, coldAt))
			load(h, cell(origin, CyclotronLayout.TARGET, Direction.NORTH), wheel("californium"), emptyTraps(2),
				item("calcium_nugget", 4));
		h.assertTrue(copper.fluids().fill(Chemical.LIQUID_HELIUM.stack(500), FluidAction.SIMULATE) == 0,
			"copper coils need no liquid helium, and take none");
		powered(h, p(0, 2, 3), copperAt, Direction.NORTH, 400);
		powered(h, p(7, 2, 11), coldAt, Direction.NORTH, 400);
		h.runAtTickTime(20, () -> {
			// helium waiting in the ion source's tank is another beam's, and no part of this one's
			long calcium = 4L * CyclotronBlockEntity.BEAM_PER_UNIT;
			h.assertTrue(cold.beamTicks() == calcium, "four nuggets of calcium, " + cold.beamTicks() + " ticks of beam");
			h.assertTrue(cold.fluids().fill(Chemical.HELIUM.stack(100), FluidAction.EXECUTE) == 100
				&& cold.beamTicks() == calcium, "helium beside it shouldn't count: " + cold.beamTicks());
			h.assertTrue(copper.status() == CyclotronBlockEntity.Status.COILS_TOO_WEAK,
				"copper coils can't bend calcium round: " + copper.status());
			h.assertTrue(cold.status() == CyclotronBlockEntity.Status.COILS_WARM,
				"dry superconducting coils should wait on liquid helium: " + cold.status());
			h.assertTrue(cold.fluids().fill(Chemical.LIQUID_HELIUM.stack(500), FluidAction.EXECUTE) == 500,
				"its cryostat should take liquid helium");
		});
		h.runAtTickTime(70, () -> {
			h.assertTrue(cold.cold() && cold.status() == CyclotronBlockEntity.Status.WORKING,
				"cold, it should run: " + cold.status());
			h.assertTrue(cold.need() == CyclotronBlockEntity.RF_HEAVY
				&& Math.abs(cold.watts() - CyclotronBlockEntity.RF_HEAVY) < CyclotronBlockEntity.RF_HEAVY * 0.05f,
				"its resonator alone should draw 6 kW for a heavy beam: " + cold.watts() + " of " + cold.need());
			h.assertTrue(cold.making().is(ModAccelerator.TRAPS.get("oganesson").get()),
				"calcium on californium makes oganesson: " + cold.making());
		});
		h.runAtTickTime(225, () -> {
			int left = cold.liquidHelium().getAmount();
			h.assertTrue(left == 498, "two millibuckets should have boiled off in about ten seconds, " + left + " left");
			h.assertTrue(holds(cold.boiledOff(), Chemical.HELIUM, 2), "and come back as helium: " + of(cold.boiledOff()));
			// a pump on any of its blocks draws it out
			IFluidHandler tanks = h.getBlockEntity(cell(coldAt, CyclotronLayout.SOURCE, Direction.NORTH))
				.getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.SOUTH).orElseThrow(IllegalStateException::new);
			FluidStack out = tanks.drain(100, FluidAction.EXECUTE);
			h.assertTrue(holds(out, Chemical.HELIUM, 2) && cold.boiledOff().isEmpty(),
				"a pump should draw the helium back out: " + of(out));
			h.succeed();
		});
	}

	/**
	 * A wheel worn its last point is bare titanium again and the beam stops on it; funnels can take a bare wheel out,
	 * but never a coated one. Two worn wheels can't be put together in a crafting grid to make one fresh.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 100)
	public static void aTargetWheelWearsBare(GameTestHelper h) {
		BlockPos origin = p(5, 2, 6), target = cell(origin, CyclotronLayout.TARGET, Direction.NORTH);
		CyclotronBlockEntity be = build(h, origin, Direction.NORTH, false);
		load(h, target, wheel("bismuth"), emptyTraps(2), item("helium_ampoule", 1));
		h.assertTrue(slots(h, target).extractItem(0, 1, false).isEmpty(), "a coated wheel stays in for the beam");
		powered(h, p(2, 2, 8), origin, Direction.NORTH, 400);
		h.runAtTickTime(40, () -> {
			h.assertTrue(be.running(), "it should run: " + be.status());
			ItemStack wheel = be.wheel();
			h.assertTrue(wheel.getMaxDamage() * CyclotronBlockEntity.WEAR_EVERY / 1200 / 60 == 6,
				"a wheel should last about six hours of beam: " + wheel.getMaxDamage() + " minutes");
			ItemStack half = wheel.copy();
			half.setDamageValue(200);
			CraftingContainer grid = new TransientCraftingContainer(new AbstractContainerMenu(null, 0) {
				@Override
				public ItemStack quickMoveStack(Player player, int slot) {
					return ItemStack.EMPTY;
				}

				@Override
				public boolean stillValid(Player player) {
					return true;
				}
			}, 2, 2);
			grid.setItem(0, half.copy());
			grid.setItem(1, half.copy());
			h.assertTrue(!half.isRepairable() && !new RepairItemRecipe(McRemix.asResource("repair"),
				CraftingBookCategory.MISC).matches(grid, h.getLevel()), "two worn wheels can't be put together into one");
			set(be, tag -> {
				ItemStack worn = wheel.copy();
				worn.setDamageValue(worn.getMaxDamage() - 1);
				tag.put("Wheel", worn.save(new CompoundTag()));
				tag.putInt("Wear", CyclotronBlockEntity.WEAR_EVERY - 10);
			});
		});
		h.runAtTickTime(70, () -> {
			h.assertTrue(be.wheel().is(ModAccelerator.TARGET_WHEEL.get()), "worn through, it should be bare: " + be.wheel());
			h.assertTrue(be.status() == CyclotronBlockEntity.Status.NO_TARGET, "and the beam stop: " + be.status());
			ItemStack out = slots(h, target).extractItem(0, 1, false);
			h.assertTrue(out.is(ModAccelerator.TARGET_WHEEL.get()) && be.wheel().isEmpty(),
				"a funnel should take the bare wheel out: " + out);
			h.succeed();
		});
	}

	/**
	 * With nothing in front of its port and sixteen filled traps waiting there, it stops until they are taken; an empty
	 * hand takes the atoms first, then the wheel, the empty traps, and the feed. A hand puts a wheel in (swapping the one
	 * there), up to sixteen empty traps, and the beam's element; a bucket of liquid helium fills a superconducting one's
	 * cryostat.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 60)
	public static void handsLoadAndEmptyACyclotron(GameTestHelper h) {
		BlockPos origin = p(5, 2, 6), target = cell(origin, CyclotronLayout.TARGET, Direction.NORTH);
		CyclotronBlockEntity be = build(h, origin, Direction.NORTH, true);
		TestPlayer player = GT.player(h, p(1, 2, 1));
		ItemStack bismuth = wheel("bismuth");
		GT.click(h, player, target, Direction.NORTH, 0.5, bismuth);
		h.assertTrue(bismuth.isEmpty() && be.wheel().is(ModAccelerator.WHEELS.get("bismuth").get()),
			"a wheel should go in by hand: " + be.wheel());
		GT.click(h, player, target, Direction.NORTH, 0.5, wheel("lead"));
		h.assertTrue(be.wheel().is(ModAccelerator.WHEELS.get("lead").get())
			&& GT.count(player, ModAccelerator.WHEELS.get("bismuth").get()) == 1,
			"another wheel should swap with it: " + be.wheel());
		ItemStack traps = emptyTraps(20);
		GT.click(h, player, target, Direction.NORTH, 0.5, traps);
		h.assertTrue(be.traps().getCount() == CyclotronBlockEntity.TRAPS && traps.getCount() == 4,
			"sixteen empty traps should go in, " + be.traps().getCount() + " did");
		GT.click(h, player, target, Direction.NORTH, 0.5,
			new ItemStack(ModFluids.chemical(Chemical.LIQUID_HELIUM).bucket().get()));
		h.assertTrue(be.liquidHelium().getAmount() == 1000 && player.getMainHandItem().is(Items.BUCKET),
			"a bucket of liquid helium should fill its cryostat: " + of(be.liquidHelium()));
		// a flask of it with the cryostat full stays in the hand: helium as it is, but no beam's feed, glass and all
		ItemStack flask = FlaskItem.of(Chemical.LIQUID_HELIUM.stack(250));
		h.assertTrue(!slots(h, target).isItemValid(1, flask) && !be.takesItem(flask),
			"a flask of liquid helium is no feed for the ion source");
		GT.click(h, player, target, Direction.NORTH, 0.5, flask);
		h.assertTrue(be.feed().isEmpty() && holds(FlaskItem.contents(player.getMainHandItem()), Chemical.LIQUID_HELIUM, 250),
			"with the cryostat full, a flask of liquid helium should stay in the hand: " + be.feed());
		ItemStack zinc = new ItemStack(com.simibubi.create.AllItems.ZINC_NUGGET.get(), 10);
		GT.click(h, player, target, Direction.NORTH, 0.5, zinc);
		h.assertTrue(be.feed().getCount() == 10 && zinc.isEmpty(), "zinc, a beam, should go in: " + be.feed());
		ItemStack copper = new ItemStack(Items.COPPER_INGOT, 3);
		GT.click(h, player, target, Direction.NORTH, 0.5, copper);
		h.assertTrue(copper.getCount() == 3 && be.feed().getCount() == 10, "copper is no beam's: it stays in the hand");
		set(be, tag -> {
			ItemStack waiting = trap("copernicium");
			waiting.setCount(CyclotronBlockEntity.WAITING);
			tag.put("Waiting", waiting.save(new CompoundTag()));
		});
		h.runAfterDelay(5, () -> {
			h.assertTrue(be.status() == CyclotronBlockEntity.Status.PORT_FULL,
				"with sixteen atoms waiting and nowhere to put them, it should stop: " + be.status());
			player.getInventory().clearContent();
			GT.click(h, player, target, Direction.NORTH, 0.5, ItemStack.EMPTY);
			h.assertTrue(GT.count(player, ModAccelerator.TRAPS.get("copernicium").get()) == 16 && be.waiting().isEmpty(),
				"an empty hand should take the atoms first");
			GT.click(h, player, target, Direction.NORTH, 0.5, ItemStack.EMPTY);
			h.assertTrue(GT.count(player, ModAccelerator.WHEELS.get("lead").get()) == 1 && be.wheel().isEmpty(),
				"then the wheel");
			GT.click(h, player, target, Direction.NORTH, 0.5, ItemStack.EMPTY);
			h.assertTrue(GT.count(player, ModAccelerator.ATOM_TRAP.get().asItem()) == 16 && be.traps().isEmpty(),
				"then the empty traps");
			GT.click(h, player, target, Direction.NORTH, 0.5, ItemStack.EMPTY);
			h.assertTrue(be.feed().isEmpty(), "then the feed");
			h.succeed();
		});
	}

	// ------------------------------------------------------------------------------------------------ the traps

	/**
	 * A filled trap set down on a block holds its atom and glows; an empty one hangs under a block as a lantern does.
	 * Broken, each drops as it was. Every filled trap counts as its element, for the Periodic Table.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 20)
	public static void atomTrapsKeepTheirAtoms(GameTestHelper h) {
		TestPlayer player = GT.player(h, p(1, 2, 1));
		GT.click(h, player, p(3, 1, 3), Direction.UP, 1, trap("oganesson"));
		BlockState standing = h.getBlockState(p(3, 2, 3));
		h.assertTrue(standing.is(ModAccelerator.ATOM_TRAP.get()) && standing.getValue(AtomTrapBlock.FILLED)
			&& !standing.getValue(AtomTrapBlock.HANGING), "a filled trap should stand on the floor: " + standing);
		h.assertTrue(((AtomTrapBlockEntity) h.getBlockEntity(p(3, 2, 3))).element() == PeriodicTable.byId("oganesson"),
			"holding its atom");
		h.assertTrue(standing.getLightEmission(h.getLevel(), h.absolutePos(p(3, 2, 3))) > 0, "and glow faintly");
		h.setBlock(p(8, 4, 8), Blocks.STONE);
		GT.click(h, player, p(8, 4, 8), Direction.DOWN, 0, emptyTraps(1));
		BlockState hanging = h.getBlockState(p(8, 3, 8));
		h.assertTrue(hanging.is(ModAccelerator.ATOM_TRAP.get()) && hanging.getValue(AtomTrapBlock.HANGING)
			&& !hanging.getValue(AtomTrapBlock.FILLED), "an empty trap should hang under a block: " + hanging);
		h.assertTrue(hanging.getLightEmission(h.getLevel(), h.absolutePos(p(8, 3, 8))) == 0, "dark, holding nothing");
		ItemStack pickaxe = new ItemStack(Items.IRON_PICKAXE);
		List<ItemStack> filled = GT.breakWith(h, p(3, 2, 3), pickaxe.copy());
		h.assertTrue(filled.size() == 1 && filled.get(0).is(ModAccelerator.TRAPS.get("oganesson").get()),
			"broken, it should drop holding its atom: " + filled);
		List<ItemStack> empty = GT.breakWith(h, p(8, 3, 8), pickaxe.copy());
		h.assertTrue(empty.size() == 1 && empty.get(0).is(ModAccelerator.ATOM_TRAP.get().asItem()),
			"and an empty one empty: " + empty);
		var traps = ItemTags.create(McRemix.asResource("atom_traps"));
		for (String id : AtomTraps.ELEMENTS) {
			ItemStack trap = trap(id);
			Element element = PeriodicTable.byId(id);
			h.assertTrue(trap.is(traps) && trap.is(ItemTags.create(McRemix.asResource("elements/" + id)))
				&& Elements.index().of(trap) == element && AtomTraps.element(trap) == element,
				id + "'s trap should count as " + id);
		}
		h.assertTrue(AtomTraps.element(emptyTraps(1)) == null && Elements.index().of(emptyTraps(1)) == null,
			"an empty trap counts as nothing");
		h.succeed();
	}

	// ------------------------------------------------------------------------------------------------ the pairs

	/**
	 * Every pair adds up: the beam's protons and the target's make the atom's. The twenty make each element only a
	 * cyclotron makes, once; beams of calcium and heavier, and only those, need superconducting coils; no atom takes
	 * longer than nihonium's hour. What the ion source burns: a nugget's worth a unit (two minutes of beam), a wire two,
	 * an ingot nine, a block 81, an ampoule one; a millibucket of a gas a unit, ten of a melt.
	 */
	@GameTest(template = GT.PLATFORM)
	public static void everyPairAddsUp(GameTestHelper h) {
		List<AcceleratingRecipe> pairs = AcceleratingRecipe.all(h.getLevel());
		h.assertTrue(pairs.size() == AtomTraps.ELEMENTS.size(), "twenty pairs, not " + pairs.size());
		Set<String> made = new HashSet<>();
		Set<String> wheels = new HashSet<>();
		for (AcceleratingRecipe pair : pairs) {
			ResourceLocation id = pair.getId();
			Element beam = pair.beam();
			ItemStack[] targets = pair.getIngredients().get(1).getItems();
			h.assertTrue(beam != null && targets.length == 1, id + " should have a beam and one wheel");
			Element target = TargetWheelItem.element(targets[0]);
			Element atom = AtomTraps.element(pair.result());
			h.assertTrue(target != null && atom != null, id + " should be a coated wheel making a filled trap");
			h.assertTrue(beam.number() + target.number() == atom.number(), id + ": " + beam.symbol() + " "
				+ beam.number() + " on " + target.symbol() + " " + target.number() + " isn't " + atom.symbol());
			h.assertTrue(made.add(atom.id()), atom.id() + " is made twice");
			wheels.add(target.id());
			h.assertTrue(pair.superconducting() == (beam.number() >= 20),
				id + ": beams of calcium and heavier, and only those, need superconducting coils");
			h.assertTrue(pair.minutes() >= 1 && pair.minutes() <= 60, id + " takes " + pair.minutes() + " minutes");
			for (ItemStack fed : pair.getIngredients().get(0).getItems())
				h.assertTrue(Elements.index().of(fed) == beam, id + "'s beam takes " + fed + ", which isn't " + beam.id());
		}
		h.assertTrue(made.equals(new HashSet<>(AtomTraps.ELEMENTS)), "the pairs should make every trap's element: "
			+ made);
		h.assertTrue(wheels.equals(new HashSet<>(ModAccelerator.TARGETS)), "every wheel should be some pair's target: "
			+ wheels);
		h.assertTrue(CyclotronBlockEntity.units(item("calcium_nugget", 1)) == 1
			&& CyclotronBlockEntity.units(item("calcium_ingot", 1)) == 9
			&& CyclotronBlockEntity.units(item("calcium_block", 1)) == 81
			&& CyclotronBlockEntity.units(item("helium_ampoule", 1)) == 1, "units of beam");
		h.assertTrue(CyclotronBlockEntity.mbPerUnit(Chemical.HELIUM.stack(1)) == 1
			&& CyclotronBlockEntity.mbPerUnit(Chemical.COMPRESSED_HELIUM.stack(1)) == 1, "a mB of helium a unit");
		h.assertTrue(CyclotronBlockEntity.BEAM_PER_UNIT == 2 * 1200, "a unit, two minutes of beam");
		// a pack's pair with a beam of no element is refused as it loads, not met by every cyclotron's tick
		JsonObject misspelt = JsonParser.parseString("{\"type\": \"esoterra_core:accelerating\", \"beam\": \"calicum\", "
			+ "\"ingredients\": [{\"tag\": \"esoterra_core:elements/calcium\"}, "
			+ "{\"item\": \"esoterra_core:californium_target_wheel\"}, {\"item\": \"esoterra_core:atom_trap\"}], "
			+ "\"results\": [{\"item\": \"esoterra_core:oganesson_atom_trap\"}]}").getAsJsonObject();
		boolean refused = false;
		try {
			ModRecipes.ACCELERATING_SERIALIZER.get().fromJson(McRemix.asResource("misspelt"), misspelt);
		} catch (JsonSyntaxException e) {
			refused = true;
		}
		h.assertTrue(refused, "a pair whose beam is no element should be refused");
		h.succeed();
	}

	// ------------------------------------------------------------------------------------------------ Every Element

	/**
	 * Holding 117 elements earns nothing more; the 118th earns Every Element, which the quest book's last quest waits
	 * on and which rolls the credits, and only once.
	 */
	@GameTest(template = GT.PLATFORM)
	public static void holdingEveryElementEarnsEveryElement(GameTestHelper h) {
		MinecraftServer server = h.getLevel().getServer();
		Advancement every = server.getAdvancements().getAdvancement(EveryElement.ADVANCEMENT);
		h.assertTrue(every != null && every.getDisplay() == null, "Every Element should be loaded, with no toast");
		ServerPlayer player = new ServerPlayer(server, h.getLevel(), new GameProfile(UUID.randomUUID(), "every_test"));
		// a connection to nowhere, which holds on to what is sent to it, the credits' packet included
		new ServerGamePacketListenerImpl(server, new Connection(PacketFlow.SERVERBOUND), player);
		try {
			List<Element> all = PeriodicTable.all();
			for (Element element : all.subList(0, all.size() - 1))
				earn(server, player, element);
			h.assertTrue(EveryElement.held(player) == 117, "117 held, not " + EveryElement.held(player));
			h.assertTrue(!player.getAdvancements().getOrStartProgress(every).isDone(), "117 of 118 is not every one");
			earn(server, player, all.get(all.size() - 1));
			h.assertTrue(EveryElement.held(player) == 118, "118 held");
			h.assertTrue(player.getAdvancements().getOrStartProgress(every).isDone(), "the last should earn Every Element");
			h.assertTrue(!EveryElement.check(player), "and only once");
		} finally {
			player.getAdvancements().stopListening();
		}
		h.succeed();
	}

	private static void earn(MinecraftServer server, ServerPlayer player, Element element) {
		Advancement advancement = server.getAdvancements().getAdvancement(McRemix.asResource("elements/" + element.id()));
		if (advancement == null)
			throw new IllegalStateException("no advancement for " + element.id());
		for (String criterion : advancement.getCriteria().keySet())
			player.getAdvancements().award(advancement, criterion);
	}

	// ------------------------------------------------------------------------------------------------ liquid helium

	/**
	 * Compressed helium goes through the expansion valve only chilled by liquid hydrogen, as at Leiden in 1908: liquid
	 * nitrogen is not cold enough: it boils away while the valve waits on hydrogen, which then goes in. A mB of liquid
	 * hydrogen boils off for each mB of liquid helium made.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 120)
	public static void heliumLiquefiesChilledByLiquidHydrogen(GameTestHelper h) {
		Liquefying.Liquefied helium = Liquefying.of(Chemical.COMPRESSED_HELIUM.fluid());
		h.assertTrue(helium != null && helium.liquid() == Chemical.LIQUID_HELIUM && helium.chill() == Chemical.LIQUID_HYDROGEN,
			"compressed helium should liquefy chilled by liquid hydrogen");
		ExpansionValveBlockEntity nitrogen = LiquidAirTests.valve(h, p(3, 2, 3));
		ExpansionValveBlockEntity hydrogen = LiquidAirTests.valve(h, p(9, 2, 3));
		h.setBlock(p(3, 3, 3), com.simibubi.create.AllBlocks.FLUID_TANK.getDefaultState());
		h.setBlock(p(9, 3, 3), com.simibubi.create.AllBlocks.FLUID_TANK.getDefaultState());
		for (ExpansionValveBlockEntity valve : List.of(nitrogen, hydrogen))
			h.assertTrue(LiquidAirTests.side(valve, Direction.EAST).fill(Chemical.COMPRESSED_HELIUM.stack(1000),
				FluidAction.EXECUTE) == 1000, "it should take compressed helium");
		h.assertTrue(LiquidAirTests.side(nitrogen, Direction.WEST).fill(Chemical.LIQUID_NITROGEN.stack(100),
			FluidAction.EXECUTE) == 100, "liquid nitrogen goes in to chill");
		h.assertTrue(LiquidAirTests.side(hydrogen, Direction.WEST).fill(Chemical.LIQUID_HYDROGEN.stack(100),
			FluidAction.EXECUTE) == 100, "and liquid hydrogen");
		h.runAtTickTime(40, () -> {
			h.assertTrue(nitrogen.liquid().isEmpty() && nitrogen.wantsChill(),
				"liquid nitrogen isn't cold enough for helium: " + of(nitrogen.liquid().getFluid()));
			h.assertTrue(nitrogen.chill().isEmpty(), "so it boils away, " + ExpansionValveBlockEntity.WRONG_CHILL_BOILS
				+ " mB a tick: " + of(nitrogen.chill().getFluid()));
			h.assertTrue(holds(hydrogen.liquid().getFluid(), Chemical.LIQUID_HELIUM, 100),
				"100 mB of liquid hydrogen should chill out 100 mB of liquid helium: " + of(hydrogen.liquid().getFluid()));
			h.assertTrue(hydrogen.chill().isEmpty(), "the hydrogen all boiled off: " + of(hydrogen.chill().getFluid()));
			h.assertTrue(LiquidAirTests.side(nitrogen, Direction.WEST).fill(Chemical.LIQUID_HYDROGEN.stack(100),
				FluidAction.EXECUTE) == 100, "the nitrogen gone, liquid hydrogen should go in where it was");
		});
		h.runAtTickTime(80, () -> {
			h.assertTrue(holds(nitrogen.liquid().getFluid(), Chemical.LIQUID_HELIUM, 100),
				"and liquefy helium there too: " + of(nitrogen.liquid().getFluid()));
			h.succeed();
		});
	}
}
