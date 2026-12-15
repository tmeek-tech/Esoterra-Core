package com.mcremix.gametest;

import static com.mcremix.gametest.ColumnTests.holds;
import static com.mcremix.gametest.ColumnTests.of;
import static com.mcremix.gametest.GT.p;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.IdentityHashMap;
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
import com.mcremix.accelerator.BeamlineBlock;
import com.mcremix.accelerator.Beamline;
import com.mcremix.accelerator.BendingMagnetBlock;
import com.mcremix.accelerator.CyclotronBlock;
import com.mcremix.accelerator.CyclotronBlockEntity;
import com.mcremix.accelerator.CyclotronLayout;
import com.mcremix.accelerator.FormedPartBlock;
import com.mcremix.accelerator.IonInjectorBlockEntity;
import com.mcremix.accelerator.IonInjectorLayout;
import com.mcremix.accelerator.RfCavityBlock;
import com.mcremix.accelerator.RfCavityBlockEntity;
import com.mcremix.accelerator.RfCavityLayout;
import com.mcremix.accelerator.TargetStationBlockEntity;
import com.mcremix.accelerator.TargetStationLayout;
import com.mcremix.accelerator.TargetWheelItem;
import com.mcremix.accelerator.TurbomolecularPumpBlock;
import com.mcremix.air.ExpansionValveBlockEntity;
import com.mcremix.air.Liquefying;
import com.mcremix.element.Element;
import com.mcremix.element.Elements;
import com.mcremix.element.EveryElement;
import com.mcremix.element.PeriodicTable;
import com.mcremix.fluids.Chemical;
import com.mcremix.lab.FlaskItem;
import com.mcremix.radiation.Radiation;
import com.mcremix.radiation.Radioactivity;
import com.mcremix.registry.ModAccelerator;
import com.mcremix.registry.ModFluids;
import com.mcremix.registry.ModRecipes;
import com.mojang.authlib.GameProfile;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlockEntity;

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
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.RepairItemRecipe;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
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
 * The accelerator and the Atom Trap (0.134.0, the element goal's last stage, cards 129 to 141; since 0.135.0 a
 * cyclotron of separate multiblocks, cards 143 to 153). A cyclotron is its magnet, 5x5x3, of copper coils or
 * superconducting ones, an RF cavity against each side, the ion injector on its top, a turbomolecular pump on each back
 * port turning at 256 RPM, and a beamline from its front to a target station, each multiblock formed when its last
 * block goes in and coming apart into its blocks. Each RF cavity draws 1 kW for a light beam and 3 kW for a heavy one;
 * copper coils draw 6 kW through the magnet's own terminals, up to 50 A, warming as they run, and water through them
 * carries the heat away; copper coils can't bend calcium and heavier, and superconducting ones only bend anything cold,
 * a cryostat of liquid helium boiling a millibucket every five seconds and giving the helium back. A beamline runs
 * level, a quadrupole at least every four blocks, round bending magnets. Each pair of beam and target makes an atom
 * every so many minutes of beam, its numbers adding up, caught in an empty Atom Trap and pushed out of the station's
 * port; the target wheel wears bare in about six hours; the station gives off a strong radiation while the beam runs.
 * Traps stand or hang as lanterns, and drop as they were. Holding all 118 elements earns Every Element, once. Liquid
 * helium is made as liquid hydrogen is, chilled by liquid hydrogen.
 */
@GameTestHolder(McRemix.ID)
@PrefixGameTestTemplate(false)
public class AcceleratorTests {

	// ------------------------------------------------------------------------------------------------ a whole cyclotron

	/**
	 * Where a whole cyclotron stands on the platform: its magnet facing north from (3, 2, 5) to (9, 5, 11), its heart at
	 * (6, 4, 11); the west RF cavity (3x3x3, facing east) from (0, 2, 7), its amplifier at (0, 2, 8), and the east one
	 * (facing west) from (10, 2, 7), its amplifier at (12, 2, 8); the ion injector at (6, 6, 8), its source on top at
	 * (6, 7, 8); the pumps at (5, 3, 12) and (7, 3, 12), turned by motors behind them; a beam pipe at (6, 3, 4) into the
	 * target station from (5, 2, 1), its target chamber at (6, 3, 3) and its port at (6, 3, 0).
	 */
	static final BlockPos MAGNET = p(3, 2, 5), WEST = p(0, 2, 7), EAST = p(10, 2, 7), INJECTOR = p(6, 6, 8),
		STATION = p(5, 2, 1), LINE = p(6, 3, 4);
	static final BlockPos HEART = p(6, 4, 11), WEST_AMPLIFIER = p(0, 2, 8), EAST_AMPLIFIER = p(12, 2, 8),
		SOURCE = p(6, 7, 8), CHAMBER = p(6, 3, 3), PORT = p(6, 3, 0);
	static final BlockPos[] PUMPS = { p(5, 3, 12), p(7, 3, 12) }, MOTORS = { p(5, 3, 13), p(7, 3, 13) };
	/** Where the supplies stand: by each amplifier, and behind the magnet's heart. */
	static final BlockPos WEST_SUPPLY = p(0, 2, 10), EAST_SUPPLY = p(12, 2, 10), MAGNET_SUPPLY = p(6, 2, 13);

	record Cyclotron(CyclotronBlockEntity magnet, RfCavityBlockEntity west, RfCavityBlockEntity east,
		IonInjectorBlockEntity injector, TargetStationBlockEntity station) {}

	/** A whole cyclotron, every part of it formed as a structure sets it down, its pumps turning at {@code rpm}. */
	static Cyclotron build(GameTestHelper h, boolean superconducting, int rpm) {
		Level level = h.getLevel();
		CyclotronLayout.build(level, h.absolutePos(MAGNET), Direction.NORTH, superconducting);
		RfCavityLayout.BLUEPRINT.build(level, h.absolutePos(WEST), Direction.EAST);
		RfCavityLayout.BLUEPRINT.build(level, h.absolutePos(EAST), Direction.WEST);
		IonInjectorLayout.BLUEPRINT.build(level, h.absolutePos(INJECTOR), Direction.NORTH);
		TargetStationLayout.BLUEPRINT.build(level, h.absolutePos(STATION), Direction.NORTH);
		pipe(h, LINE, Direction.Axis.Z, false);
		pumps(h, rpm);
		return new Cyclotron((CyclotronBlockEntity) h.getBlockEntity(HEART),
			(RfCavityBlockEntity) h.getBlockEntity(WEST_AMPLIFIER), (RfCavityBlockEntity) h.getBlockEntity(EAST_AMPLIFIER),
			(IonInjectorBlockEntity) h.getBlockEntity(SOURCE), (TargetStationBlockEntity) h.getBlockEntity(CHAMBER));
	}

	/** A pump on each back port, a motor behind each turning at {@code rpm}. */
	static void pumps(GameTestHelper h, int rpm) {
		for (int i = 0; i < 2; i++) {
			h.setBlock(PUMPS[i], ModAccelerator.TURBOMOLECULAR_PUMP.getDefaultState()
				.setValue(TurbomolecularPumpBlock.HORIZONTAL_FACING, Direction.NORTH));
			GT.motor(h, MOTORS[i], Direction.NORTH, rpm);
		}
	}

	static void pipe(GameTestHelper h, BlockPos rel, Direction.Axis axis, boolean quadrupole) {
		h.setBlock(rel, (quadrupole ? ModAccelerator.QUADRUPOLE_MAGNET : ModAccelerator.BEAM_PIPE).getDefaultState()
			.setValue(BeamlineBlock.AXIS, axis));
	}

	/** Supplies of {@code rf} volts wired across each RF cavity's terminals, and of {@code coils} across the magnet's. */
	static void powered(GameTestHelper h, float rf, float coils) {
		if (rf > 0) {
			ElectrolysisTests.source(h, WEST_SUPPLY, rf);
			ElectrolysisTests.wireUp(h, WEST_SUPPLY, WEST_AMPLIFIER);
			ElectrolysisTests.source(h, EAST_SUPPLY, rf);
			ElectrolysisTests.wireUp(h, EAST_SUPPLY, EAST_AMPLIFIER);
		}
		if (coils > 0) {
			ElectrolysisTests.source(h, MAGNET_SUPPLY, coils);
			ElectrolysisTests.wireUp(h, MAGNET_SUPPLY, HEART);
		}
	}

	/** Things put in as a funnel or chute puts them in, through the block at {@code rel}. */
	static void load(GameTestHelper h, BlockPos rel, ItemStack... stacks) {
		IItemHandler slots = slots(h, rel);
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

	/** Sets numbers in a block entity's saved state, as if it had run that far. */
	static void set(BlockEntity be, java.util.function.Consumer<CompoundTag> change) {
		CompoundTag tag = be.saveWithoutMetadata();
		change.accept(tag);
		be.load(tag);
	}

	static int count(List<ItemStack> stacks, Item item) {
		return stacks.stream().filter(s -> s.is(item)).mapToInt(ItemStack::getCount).sum();
	}

	static int count(List<ItemStack> stacks, ItemStack like) {
		return stacks.stream().filter(s -> ItemStack.isSameItemSameTags(s, like)).mapToInt(ItemStack::getCount).sum();
	}

	static void assertStatus(GameTestHelper h, CyclotronBlockEntity magnet, CyclotronBlockEntity.Status status,
		String why) {
		h.assertTrue(magnet.status() == status, why + ": should be " + status + ", is " + magnet.status());
	}

	// ------------------------------------------------------------------------------------------------ forming

	/**
	 * Laid block by block, each part forms when its last block goes in: the magnet (it fits any way round) facing its
	 * builder, an RF cavity facing away from its amplifier, the target station facing away from its target chamber, and
	 * the ion injector, standing on the magnet, facing the way the magnet does whichever way its builder looks.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 20)
	public static void eachPartFormsWhenItsLastBlockGoesIn(GameTestHelper h) {
		Level level = h.getLevel();
		CyclotronLayout.COPPER.lay(level, h.absolutePos(MAGNET), Direction.NORTH, CyclotronLayout.DEE);
		RfCavityLayout.BLUEPRINT.lay(level, h.absolutePos(WEST), Direction.EAST, RfCavityLayout.HEART);
		IonInjectorLayout.BLUEPRINT.lay(level, h.absolutePos(INJECTOR), Direction.NORTH, IonInjectorLayout.HEART);
		TargetStationLayout.BLUEPRINT.lay(level, h.absolutePos(STATION), Direction.NORTH, TargetStationLayout.HEART);
		TestPlayer player = GT.player(h, p(13, 2, 2));
		BlockPos dee = CyclotronLayout.COPPER.at(MAGNET, CyclotronLayout.DEE, Direction.NORTH);
		AssemblyTests.place(h, player, dee, ModAccelerator.DEE_CHAMBER.get());
		AssemblyTests.place(h, player, WEST_AMPLIFIER, ModAccelerator.RF_AMPLIFIER.get());
		AssemblyTests.place(h, player, CHAMBER, ModAccelerator.TARGET_CHAMBER.get());
		player.setYRot(90);
		h.runAfterDelay(2, () -> {
			// the injector's source goes in once the magnet under it has formed, by the same builder looking west
			AssemblyTests.place(h, player, SOURCE, ModAccelerator.ION_SOURCE.get());
		});
		h.runAfterDelay(5, () -> {
			AssemblyTests.assertFormed(h, CyclotronLayout.COPPER, MAGNET, Direction.NORTH);
			AssemblyTests.assertFormed(h, RfCavityLayout.BLUEPRINT, WEST, Direction.EAST);
			AssemblyTests.assertFormed(h, TargetStationLayout.BLUEPRINT, STATION, Direction.NORTH);
			AssemblyTests.assertFormed(h, IonInjectorLayout.BLUEPRINT, INJECTOR, Direction.NORTH);
			h.assertTrue(h.getBlockEntity(HEART) instanceof CyclotronBlockEntity magnet && !magnet.superconducting(),
				"the copper magnet's heart should be the middle of its upper plate's back");
			h.succeed();
		});
	}

	/**
	 * A superconducting magnet forms when its last coil goes in, facing its builder, someone looking west (since
	 * 0.138.0 a test of its own: two magnets seven blocks square and the rest of a cyclotron don't fit one platform).
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 20)
	public static void aSuperconductingMagnetFormsWhenItsLastCoilGoesIn(GameTestHelper h) {
		BlockPos cold = p(4, 2, 4);
		int lastCoil = CyclotronLayout.MAGNET.part(2, 0, 2);
		CyclotronLayout.SUPERCONDUCTING.lay(h.getLevel(), h.absolutePos(cold), Direction.EAST, lastCoil);
		TestPlayer player = GT.player(h, p(13, 2, 2));
		player.setYRot(90);
		AssemblyTests.place(h, player, CyclotronLayout.SUPERCONDUCTING.at(cold, lastCoil, Direction.EAST),
			ModAccelerator.SUPERCONDUCTING_MAGNET_COIL.get());
		h.runAfterDelay(2, () -> {
			AssemblyTests.assertFormed(h, CyclotronLayout.SUPERCONDUCTING, cold, Direction.EAST);
			BlockPos coldHeart = CyclotronLayout.SUPERCONDUCTING.at(cold, CyclotronLayout.HEART, Direction.EAST);
			h.assertTrue(h.getBlockEntity(coldHeart) instanceof CyclotronBlockEntity magnet && magnet.superconducting(),
				"its heart should be its own, superconducting: " + coldHeart);
			h.succeed();
		});
	}

	/**
	 * Broken, a part comes apart into the blocks it was built of: the target station drops its target chamber, its wheel
	 * and its traps; the ion injector its source and its feed; the magnet the block broken.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 20)
	public static void aPartComesApartIntoItsBlocksAndWhatItHeld(GameTestHelper h) {
		build(h, false, 256);
		load(h, CHAMBER, wheel("bismuth"), emptyTraps(4));
		load(h, SOURCE, item("helium_ampoule", 3));
		ItemStack pickaxe = new ItemStack(Items.IRON_PICKAXE);
		List<ItemStack> station = GT.breakWith(h, CHAMBER, pickaxe.copy());
		h.assertTrue(count(station, ModAccelerator.TARGET_CHAMBER.get().asItem()) == 1
			&& count(station, wheel("bismuth")) == 1 && count(station, ModAccelerator.ATOM_TRAP.get().asItem()) == 4,
			"its target chamber, wheel and four traps should drop: " + station);
		AssemblyTests.assertTakenApart(h, TargetStationLayout.BLUEPRINT, STATION, Direction.NORTH, CHAMBER);
		List<ItemStack> injector = GT.breakWith(h, SOURCE, pickaxe.copy());
		h.assertTrue(count(injector, ModAccelerator.ION_SOURCE.get().asItem()) == 1
			&& count(injector, item("helium_ampoule", 1).getItem()) == 3, "its source and feed should drop: " + injector);
		AssemblyTests.assertTakenApart(h, IonInjectorLayout.BLUEPRINT, INJECTOR, Direction.NORTH, SOURCE);
		List<ItemStack> magnet = GT.breakWith(h, HEART, pickaxe.copy());
		h.assertTrue(count(magnet, AllBlocks.INDUSTRIAL_IRON_BLOCK.get().asItem()) == 1,
			"the magnet's heart is a block of its yoke: " + magnet);
		AssemblyTests.assertTakenApart(h, CyclotronLayout.COPPER, MAGNET, Direction.NORTH, HEART);
		h.succeed();
	}

	// ------------------------------------------------------------------------------------------------ running

	/**
	 * A whole copper cyclotron fed helium ampoules, with a bismuth wheel and empty traps in its target station, wired to
	 * 400 V, runs: its magnet's coils draw 6 kW and each RF cavity 1 kW; its heart and viewports light, each cavity's
	 * valves, the injector's window and the target chamber, and the station gives off the beam's radiation. An atom of
	 * astatine comes after a minute of beam: a trap filled, and pushed out of the station's port into the chest there.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 160)
	public static void aCopperCyclotronMakesAstatineFromHeliumOnBismuth(GameTestHelper h) {
		Cyclotron c = build(h, false, 256);
		h.setBlock(PORT, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.SOUTH));
		h.assertTrue(c.station().port().equals(h.absolutePos(PORT)), "the chest should stand in its port: "
			+ c.station().port());
		load(h, CHAMBER, wheel("bismuth"), emptyTraps(4));
		load(h, SOURCE, item("helium_ampoule", 2));
		h.assertTrue(c.injector().feed().getCount() == 2 && c.station().traps().getCount() == 4
			&& !c.station().wheel().isEmpty(), "its wheel and traps should go into the station, its feed the injector");
		powered(h, 400, 400);
		h.runAtTickTime(60, () -> {
			CyclotronBlockEntity magnet = c.magnet();
			assertStatus(h, magnet, CyclotronBlockEntity.Status.WORKING, "it should run");
			float coils = CyclotronBlockEntity.COPPER_COILS;
			h.assertTrue(magnet.need() == coils && Math.abs(magnet.watts() - coils) < coils * 0.05f,
				"its coils should draw 6 kW, draw " + magnet.watts() + " W of " + magnet.need());
			for (RfCavityBlockEntity cavity : List.of(c.west(), c.east()))
				h.assertTrue(cavity.demand() == RfCavityBlockEntity.LIGHT
					&& Math.abs(cavity.watts() - RfCavityBlockEntity.LIGHT) < RfCavityBlockEntity.LIGHT * 0.05f,
					"each RF cavity should draw 1 kW for a light beam, draws " + cavity.watts() + " of " + cavity.demand());
			h.assertTrue(h.getBlockState(HEART).getValue(CyclotronBlock.LIT), "its heart should glow");
			for (int part = 0; part < CyclotronLayout.PARTS; part++) {
				BlockPos at = CyclotronLayout.COPPER.at(MAGNET, part, Direction.NORTH);
				BlockState state = h.getBlockState(at);
				if (part != CyclotronLayout.HEART)
					h.assertTrue(state.getValue(FormedPartBlock.LIT) == CyclotronLayout.glows(part),
						"part " + part + " should glow only for a viewport: " + state);
			}
			for (BlockPos amplifier : List.of(WEST_AMPLIFIER, EAST_AMPLIFIER))
				h.assertTrue(h.getBlockState(amplifier).getValue(RfCavityBlock.LIT), "each amplifier's valves glow");
			h.assertTrue(h.getBlockState(SOURCE).getValue(FormedPartBlock.LIT)
				&& c.injector().glow() == (PeriodicTable.byId("helium").colour() | 0xFF000000),
				"the injector's window glows helium's colour: " + Integer.toHexString(c.injector().glow()));
			h.assertTrue(h.getBlockState(CHAMBER).getValue(FormedPartBlock.LIT), "and the target chamber");
			double dose = c.station().radioactivity();
			h.assertTrue(dose == Radioactivity.of(c.station().wheel()) + TargetStationBlockEntity.BEAM_DOSE,
				"the station should give off the beam's radiation, gives " + dose);
			h.assertTrue(c.injector().feed().getCount() == 1, "one ampoule should be burning, one waiting: "
				+ c.injector().feed());
			h.assertTrue(magnet.making().is(ModAccelerator.TRAPS.get("astatine").get()) && magnet.progress() > 0,
				"it should be making astatine: " + magnet.making() + " at " + magnet.progress());
			h.assertTrue(magnet.displayLines().size() == 2, "a Display Link shows what it makes and when the next comes");
			h.assertTrue(magnet.beamline().reaches() && magnet.beamline().length() == 1 && magnet.pumpsAtSpeed() == 2,
				"its beamline, a block long, should reach the station, and both pumps turn fast enough");
			// a minute of beam, all but a second of it
			set(magnet, tag -> tag.putInt("Progress", 1200 - 20));
		});
		h.runAtTickTime(110, () -> {
			IItemHandler chest = h.getBlockEntity(PORT).getCapability(ForgeCapabilities.ITEM_HANDLER)
				.orElseThrow(IllegalStateException::new);
			int caught = 0;
			for (int slot = 0; slot < chest.getSlots(); slot++)
				if (chest.getStackInSlot(slot).is(ModAccelerator.TRAPS.get("astatine").get()))
					caught += chest.getStackInSlot(slot).getCount();
			h.assertTrue(caught == 1, "an atom of astatine should be in the chest, " + caught + " are");
			h.assertTrue(c.station().traps().getCount() == 3 && c.station().waiting().isEmpty()
				&& c.magnet().progress() < 0.1f, "a trap used, none waiting and the next atom begun: "
					+ c.station().traps() + ", " + c.station().waiting() + ", " + c.magnet().progress());
			h.assertTrue(c.magnet().running(), "and it runs on");
			h.succeed();
		});
	}

	/**
	 * Built a part at a time, the magnet says what it waits on, in turn: an ion injector, the RF cavities, a vacuum (its
	 * pumps too slow at 16 RPM), a beamline, one that reaches a station, a target, its beam's feed; and, fed calcium for
	 * a californium target, that copper coils can't bend so stiff a beam. A copper magnet takes no liquid helium.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 260)
	public static void aMagnetSaysWhatItWaitsOn(GameTestHelper h) {
		Level level = h.getLevel();
		BlockPos heart = CyclotronLayout.build(level, h.absolutePos(MAGNET), Direction.NORTH, false);
		CyclotronBlockEntity magnet = (CyclotronBlockEntity) level.getBlockEntity(heart);
		h.assertTrue(magnet.fluids().fill(Chemical.LIQUID_HELIUM.stack(500), FluidAction.SIMULATE) == 0,
			"copper coils need no liquid helium, and take none");
		h.runAtTickTime(25, () -> {
			assertStatus(h, magnet, CyclotronBlockEntity.Status.NO_INJECTOR, "alone");
			IonInjectorLayout.BLUEPRINT.build(level, h.absolutePos(INJECTOR), Direction.NORTH);
			RfCavityLayout.BLUEPRINT.build(level, h.absolutePos(WEST), Direction.EAST);
		});
		h.runAtTickTime(55, () -> {
			assertStatus(h, magnet, CyclotronBlockEntity.Status.NO_RF, "with one RF cavity");
			RfCavityLayout.BLUEPRINT.build(level, h.absolutePos(EAST), Direction.WEST);
			pumps(h, 16);
		});
		h.runAtTickTime(85, () -> {
			assertStatus(h, magnet, CyclotronBlockEntity.Status.NO_VACUUM, "its pumps at 16 RPM");
			for (BlockPos motor : MOTORS)
				((CreativeMotorBlockEntity) h.getBlockEntity(motor)).generatedSpeed.setValue(256);
		});
		h.runAtTickTime(115, () -> {
			assertStatus(h, magnet, CyclotronBlockEntity.Status.NO_BEAMLINE, "nothing before its front port");
			h.assertTrue(magnet.pumpsAtSpeed() == 2, "both pumps at 256 RPM: " + magnet.pumpsAtSpeed());
			pipe(h, LINE, Direction.Axis.Z, false);
			h.setBlock(CHAMBER, Blocks.STONE);
		});
		h.runAtTickTime(145, () -> {
			assertStatus(h, magnet, CyclotronBlockEntity.Status.BEAM_STOPPED, "a pipe into stone");
			h.setBlock(CHAMBER, Blocks.AIR);
			TargetStationLayout.BLUEPRINT.build(level, h.absolutePos(STATION), Direction.NORTH);
		});
		h.runAtTickTime(175, () -> {
			assertStatus(h, magnet, CyclotronBlockEntity.Status.NO_TARGET, "the station empty");
			load(h, CHAMBER, wheel("californium"), emptyTraps(2));
		});
		h.runAtTickTime(205, () -> {
			assertStatus(h, magnet, CyclotronBlockEntity.Status.NO_FEED, "nothing in the injector");
			load(h, SOURCE, item("calcium_nugget", 2));
		});
		h.runAtTickTime(235, () -> {
			assertStatus(h, magnet, CyclotronBlockEntity.Status.COILS_TOO_WEAK, "calcium on copper coils");
			h.succeed();
		});
	}

	/**
	 * Unwired, the magnet's copper coils have no power, and it says so; at 100 V they can draw no more than 50 A, 5 kW of
	 * the 6 they want, and it waits short of power, burning none of its feed.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 140)
	public static void aWeakSupplyLeavesTheCoilsShort(GameTestHelper h) {
		Cyclotron c = build(h, false, 256);
		load(h, CHAMBER, wheel("bismuth"), emptyTraps(2));
		load(h, SOURCE, item("helium_ampoule", 1));
		powered(h, 400, 0);
		h.runAtTickTime(50, () -> {
			assertStatus(h, c.magnet(), CyclotronBlockEntity.Status.NO_POWER, "its coils unwired");
			ElectrolysisTests.source(h, MAGNET_SUPPLY, 100);
			ElectrolysisTests.wireUp(h, MAGNET_SUPPLY, HEART);
		});
		h.runAtTickTime(120, () -> {
			CyclotronBlockEntity magnet = c.magnet();
			assertStatus(h, magnet, CyclotronBlockEntity.Status.TOO_WEAK, "at 100 V, " + magnet.watts() + " W");
			h.assertTrue(magnet.watts() > 4000 && magnet.watts() < 5200, "drawing its most, 50 A, about 5 kW: "
				+ magnet.watts());
			h.assertTrue(magnet.progress() == 0 && c.injector().feed().getCount() == 1, "and burning none of its feed");
			h.succeed();
		});
	}

	/**
	 * Superconducting coils bend a calcium beam, but only cold: dry, the magnet waits on liquid helium; cold, on its RF
	 * cavities' power; wired, each cavity draws 3 kW for the heavy beam and the coils nothing. The cryostat boils a
	 * millibucket every five seconds and gives the helium back for a pump on any block of the magnet.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 240)
	public static void heavyBeamsNeedColdSuperconductingCoils(GameTestHelper h) {
		Cyclotron c = build(h, true, 256);
		load(h, CHAMBER, wheel("californium"), emptyTraps(2));
		load(h, SOURCE, item("calcium_nugget", 4));
		CyclotronBlockEntity magnet = c.magnet();
		h.runAtTickTime(20, () -> {
			long calcium = 4L * CyclotronBlockEntity.BEAM_PER_UNIT;
			h.assertTrue(c.injector().beamTicks() == calcium, "four nuggets of calcium, " + c.injector().beamTicks()
				+ " ticks of beam");
			assertStatus(h, magnet, CyclotronBlockEntity.Status.COILS_WARM, "dry superconducting coils");
			h.assertTrue(magnet.fluids().fill(Chemical.LIQUID_HELIUM.stack(500), FluidAction.EXECUTE) == 500,
				"its cryostat should take liquid helium");
		});
		h.runAtTickTime(50, () -> {
			h.assertTrue(magnet.cold(), "with 500 mB it should be cold");
			assertStatus(h, magnet, CyclotronBlockEntity.Status.RF_NO_POWER, "cold, its RF cavities unwired");
			powered(h, 400, 0);
		});
		h.runAtTickTime(110, () -> {
			assertStatus(h, magnet, CyclotronBlockEntity.Status.WORKING, "wired");
			h.assertTrue(magnet.need() == 0 && magnet.watts() == 0, "its coils draw nothing: " + magnet.watts());
			for (RfCavityBlockEntity cavity : List.of(c.west(), c.east()))
				h.assertTrue(cavity.demand() == RfCavityBlockEntity.HEAVY
					&& Math.abs(cavity.watts() - RfCavityBlockEntity.HEAVY) < RfCavityBlockEntity.HEAVY * 0.05f,
					"each RF cavity should draw 3 kW for a heavy beam: " + cavity.watts() + " of " + cavity.demand());
			h.assertTrue(magnet.making().is(ModAccelerator.TRAPS.get("oganesson").get()),
				"calcium on californium makes oganesson: " + magnet.making());
		});
		h.runAtTickTime(225, () -> {
			int left = magnet.liquidHelium().getAmount();
			h.assertTrue(left == 498, "two millibuckets should have boiled off in about ten seconds, " + left + " left");
			h.assertTrue(holds(magnet.boiledOff(), Chemical.HELIUM, 2), "and come back as helium: "
				+ of(magnet.boiledOff()));
			IFluidHandler tanks = h.getBlockEntity(CyclotronLayout.SUPERCONDUCTING.at(MAGNET, 0, Direction.NORTH))
				.getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.SOUTH).orElseThrow(IllegalStateException::new);
			FluidStack out = tanks.drain(100, FluidAction.EXECUTE);
			h.assertTrue(holds(out, Chemical.HELIUM, 2) && magnet.boiledOff().isEmpty(),
				"a pump on any block should draw the helium back out: " + of(out));
			h.succeed();
		});
	}

	/**
	 * Copper coils hot from running give their heat to water piped through them, which comes back out warm; dry, they
	 * hardly cool. Past 120 °C they stop until they have cooled.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 80)
	public static void waterCarriesTheCopperCoilsHeatAway(GameTestHelper h) {
		Level level = h.getLevel();
		CyclotronBlockEntity wet = (CyclotronBlockEntity) level.getBlockEntity(
			CyclotronLayout.build(level, h.absolutePos(p(0, 2, 0)), Direction.NORTH, false));
		CyclotronBlockEntity dry = (CyclotronBlockEntity) level.getBlockEntity(
			CyclotronLayout.build(level, h.absolutePos(p(8, 2, 0)), Direction.NORTH, false));
		h.assertTrue(wet.fluids().fill(new FluidStack(Fluids.WATER, 1000), FluidAction.EXECUTE) == 1000,
			"water should go into its coils");
		wet.coilTemperature(100);
		dry.coilTemperature(100);
		h.assertTrue(!wet.coilsHot(), "at 100 °C they still run");
		h.runAtTickTime(50, () -> {
			h.assertTrue(wet.coilTemperature() < dry.coilTemperature() - 0.5f, "water should cool them faster: "
				+ wet.coilTemperature() + " °C wet, " + dry.coilTemperature() + " °C dry");
			h.assertTrue(holds(wet.jacket().output.getFluid(), Chemical.WARM_WATER, wet.jacket().output.getFluidAmount())
				&& wet.jacket().output.getFluidAmount() > 20, "and come back out warm: " + of(wet.jacket().output.getFluid()));
			FluidStack out = wet.fluids().drain(1000, FluidAction.EXECUTE);
			h.assertTrue(holds(out, Chemical.WARM_WATER, out.getAmount()) && out.getAmount() > 20,
				"a pump draws the warm water out: " + of(out));
			dry.coilTemperature(130);
			h.assertTrue(dry.coilsHot(), "past 120 °C they stop");
			dry.coilTemperature(100);
			h.assertTrue(dry.coilsHot(), "and stay stopped above 80 °C");
			dry.coilTemperature(70);
			h.assertTrue(!dry.coilsHot(), "cooled under 80 °C, they run again");
			h.succeed();
		});
	}

	/**
	 * A station gives off its wheel's radiation once, from its target chamber: none of its other blocks, which hand on
	 * the chamber's slots to funnels, counts the wheel again through them. A californium wheel's 6, not 12.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 20)
	public static void aStationGivesOffItsWheelOnce(GameTestHelper h) {
		TargetStationLayout.BLUEPRINT.build(h.getLevel(), h.absolutePos(STATION), Direction.NORTH);
		load(h, CHAMBER, wheel("californium"));
		TargetStationBlockEntity station = (TargetStationBlockEntity) h.getBlockEntity(CHAMBER);
		double own = Radioactivity.of(station.wheel());
		h.assertTrue(own > 0 && station.radioactivity() == own, "a californium wheel should give off its own: "
			+ station.radioactivity() + " of " + own);
		// as radiation counts what the blocks round a player hold: each block entity, each inventory once
		Set<Object> seen = Collections.newSetFromMap(new IdentityHashMap<>());
		double counted = 0;
		for (int part = 0; part < TargetStationLayout.PARTS; part++) {
			BlockEntity be = h.getLevel().getBlockEntity(
				TargetStationLayout.BLUEPRINT.at(h.absolutePos(STATION), part, Direction.NORTH));
			if (be != null)
				counted += Radiation.holds(be, seen);
		}
		h.assertTrue(Math.abs(counted - own) < 1e-9, "the whole station should give off " + own + ", gives " + counted);
		h.succeed();
	}

	/**
	 * A wheel worn its last point is bare titanium again and the beam stops on it; funnels can take a bare wheel out of
	 * the station, but never a coated one. Two worn wheels can't be put together in a crafting grid to make one fresh.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 120)
	public static void aTargetWheelWearsBare(GameTestHelper h) {
		Cyclotron c = build(h, false, 256);
		load(h, CHAMBER, wheel("bismuth"), emptyTraps(2));
		load(h, SOURCE, item("helium_ampoule", 1));
		h.assertTrue(slots(h, CHAMBER).extractItem(0, 1, false).isEmpty(), "a coated wheel stays in for the beam");
		powered(h, 400, 400);
		h.runAtTickTime(60, () -> {
			h.assertTrue(c.magnet().running(), "it should run: " + c.magnet().status());
			ItemStack wheel = c.station().wheel();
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
			set(c.station(), tag -> {
				ItemStack worn = wheel.copy();
				worn.setDamageValue(worn.getMaxDamage() - 1);
				tag.put("Wheel", worn.save(new CompoundTag()));
			});
			set(c.magnet(), tag -> tag.putInt("Wear", CyclotronBlockEntity.WEAR_EVERY - 10));
		});
		h.runAtTickTime(95, () -> {
			h.assertTrue(c.station().wheel().is(ModAccelerator.TARGET_WHEEL.get()), "worn through, it should be bare: "
				+ c.station().wheel());
			assertStatus(h, c.magnet(), CyclotronBlockEntity.Status.NO_TARGET, "on a bare wheel the beam stops");
			ItemStack out = slots(h, CHAMBER).extractItem(0, 1, false);
			h.assertTrue(out.is(ModAccelerator.TARGET_WHEEL.get()) && c.station().wheel().isEmpty(),
				"a funnel should take the bare wheel out: " + out);
			h.succeed();
		});
	}

	/**
	 * With sixteen filled traps waiting in the port and nothing before it, the cyclotron stops until they are taken; an
	 * empty hand on the station takes the atoms first, then the wheel, then the empty traps, and on the injector its
	 * feed. A hand puts a wheel in (swapping the one there), up to sixteen empty traps, and the beam's element into the
	 * injector, but no other; a bucket of liquid helium fills a superconducting magnet's cryostat, and a flask of it is
	 * no beam's feed.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 80)
	public static void handsLoadAndEmptyTheParts(GameTestHelper h) {
		Cyclotron c = build(h, true, 256);
		TestPlayer player = GT.player(h, p(13, 2, 1));
		ItemStack bismuth = wheel("bismuth");
		GT.click(h, player, CHAMBER, Direction.UP, 0.5, bismuth);
		h.assertTrue(bismuth.isEmpty() && c.station().wheel().is(ModAccelerator.WHEELS.get("bismuth").get()),
			"a wheel should go in by hand: " + c.station().wheel());
		GT.click(h, player, CHAMBER, Direction.UP, 0.5, wheel("lead"));
		h.assertTrue(c.station().wheel().is(ModAccelerator.WHEELS.get("lead").get())
			&& GT.count(player, ModAccelerator.WHEELS.get("bismuth").get()) == 1,
			"another wheel should swap with it: " + c.station().wheel());
		ItemStack traps = emptyTraps(20);
		GT.click(h, player, CHAMBER, Direction.UP, 0.5, traps);
		h.assertTrue(c.station().traps().getCount() == TargetStationBlockEntity.TRAPS && traps.getCount() == 4,
			"sixteen empty traps should go in, " + c.station().traps().getCount() + " did");
		GT.click(h, player, HEART, Direction.UP, 0.5,
			new ItemStack(ModFluids.chemical(Chemical.LIQUID_HELIUM).bucket().get()));
		h.assertTrue(c.magnet().liquidHelium().getAmount() == 1000 && player.getMainHandItem().is(Items.BUCKET),
			"a bucket of liquid helium should fill its cryostat: " + of(c.magnet().liquidHelium()));
		ItemStack flask = FlaskItem.of(Chemical.LIQUID_HELIUM.stack(250));
		h.assertTrue(!slots(h, SOURCE).isItemValid(0, flask) && !c.injector().isFeed(flask),
			"a flask of liquid helium is no feed for the ion source");
		GT.click(h, player, SOURCE, Direction.NORTH, 0.5, flask);
		h.assertTrue(c.injector().feed().isEmpty()
			&& holds(FlaskItem.contents(player.getMainHandItem()), Chemical.LIQUID_HELIUM, 250),
			"poured on the injector, a flask of liquid helium should stay in the hand: " + c.injector().feed());
		ItemStack zinc = new ItemStack(com.simibubi.create.AllItems.ZINC_NUGGET.get(), 10);
		GT.click(h, player, SOURCE, Direction.NORTH, 0.5, zinc);
		h.assertTrue(c.injector().feed().getCount() == 10 && zinc.isEmpty(), "zinc, a beam, should go in: "
			+ c.injector().feed());
		ItemStack copper = new ItemStack(Items.COPPER_INGOT, 3);
		GT.click(h, player, SOURCE, Direction.NORTH, 0.5, copper);
		h.assertTrue(copper.getCount() == 3 && c.injector().feed().getCount() == 10,
			"copper is no beam's: it stays in the hand");
		set(c.station(), tag -> {
			ItemStack waiting = trap("copernicium");
			waiting.setCount(TargetStationBlockEntity.WAITING);
			tag.put("Waiting", waiting.save(new CompoundTag()));
		});
		h.runAtTickTime(50, () -> {
			assertStatus(h, c.magnet(), CyclotronBlockEntity.Status.PORT_FULL,
				"with sixteen atoms waiting and nowhere to put them");
			player.getInventory().clearContent();
			GT.click(h, player, CHAMBER, Direction.UP, 0.5, ItemStack.EMPTY);
			h.assertTrue(GT.count(player, ModAccelerator.TRAPS.get("copernicium").get()) == 16
				&& c.station().waiting().isEmpty(), "an empty hand should take the atoms first");
			GT.click(h, player, CHAMBER, Direction.UP, 0.5, ItemStack.EMPTY);
			h.assertTrue(GT.count(player, ModAccelerator.WHEELS.get("lead").get()) == 1 && c.station().wheel().isEmpty(),
				"then the wheel");
			GT.click(h, player, CHAMBER, Direction.UP, 0.5, ItemStack.EMPTY);
			h.assertTrue(GT.count(player, ModAccelerator.ATOM_TRAP.get().asItem()) == 16 && c.station().traps().isEmpty(),
				"then the empty traps");
			GT.click(h, player, SOURCE, Direction.NORTH, 0.5, ItemStack.EMPTY);
			h.assertTrue(c.injector().feed().isEmpty() && GT.count(player, com.simibubi.create.AllItems.ZINC_NUGGET.get())
				== 10, "and on the injector, its feed");
			h.succeed();
		});
	}

	// ------------------------------------------------------------------------------------------------ the beamline

	/**
	 * A beamline: nothing before the port is none; one running into stone, or into a pipe crosswise, stops there; five
	 * blocks on end with no quadrupole lose the beam; with one at least every four, round a bending magnet, it reaches a
	 * target station facing the way it goes, its length and quadrupoles counted. A bending magnet placed at a beamline's
	 * end turns it right, or left placed sneaking.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 20)
	public static void aBeamlineTakesTheBeamToAStation(GameTestHelper h) {
		Level level = h.getLevel();
		h.assertTrue(Beamline.walk(level, h.absolutePos(p(14, 3, 14)), Direction.NORTH).problem()
			== Beamline.Problem.NOTHING, "nothing at all");
		pipe(h, p(6, 3, 4), Direction.Axis.X, false);
		pipe(h, p(5, 3, 4), Direction.Axis.X, false);
		h.setBlock(p(4, 3, 4), Blocks.STONE);
		Beamline.Walk stopped = Beamline.walk(level, h.absolutePos(p(6, 3, 4)), Direction.WEST);
		h.assertTrue(stopped.problem() == Beamline.Problem.STOPPED && stopped.length() == 2
			&& h.absolutePos(p(4, 3, 4)).equals(stopped.stoppedAt()), "two pipes into stone: " + stopped);
		pipe(h, p(13, 3, 6), Direction.Axis.X, false);
		pipe(h, p(12, 3, 6), Direction.Axis.Z, false);
		Beamline.Walk crosswise = Beamline.walk(level, h.absolutePos(p(13, 3, 6)), Direction.WEST);
		h.assertTrue(crosswise.problem() == Beamline.Problem.STOPPED && crosswise.length() == 1,
			"into a pipe crosswise: " + crosswise);
		for (int x = 5; x <= 9; x++)
			pipe(h, p(x, 3, 1), Direction.Axis.X, false);
		Beamline.Walk spread = Beamline.walk(level, h.absolutePos(p(9, 3, 1)), Direction.WEST);
		h.assertTrue(spread.problem() == Beamline.Problem.UNFOCUSED && spread.length() == 5,
			"five pipes on end lose the beam: " + spread);
		// north from (2, 3, 14), a quadrupole two blocks on, east round a bend at (2, 3, 9), into a station facing east
		for (int z = 10; z <= 14; z++)
			pipe(h, p(2, 3, z), Direction.Axis.Z, z == 12);
		TestPlayer player = GT.player(h, p(1, 2, 12));
		h.setBlock(p(2, 2, 9), Blocks.STONE);
		GT.click(h, player, p(2, 2, 9), Direction.UP, 1, ModAccelerator.BENDING_MAGNET.asStack());
		BlockState bend = h.getBlockState(p(2, 3, 9));
		h.assertTrue(bend.is(ModAccelerator.BENDING_MAGNET.get())
			&& bend.getValue(BendingMagnetBlock.CORNER) == BendingMagnetBlock.Corner.of(Direction.SOUTH, Direction.EAST),
			"placed at a beamline's end, a bending magnet turns it right: " + bend);
		for (int x = 3; x <= 6; x++)
			pipe(h, p(x, 3, 9), Direction.Axis.X, x == 4);
		TargetStationLayout.BLUEPRINT.build(level, h.absolutePos(p(7, 2, 8)), Direction.EAST);
		Beamline.Walk reaches = Beamline.walk(level, h.absolutePos(p(2, 3, 14)), Direction.NORTH);
		h.assertTrue(reaches.reaches() && reaches.length() == 10 && reaches.quadrupoles() == 2
			&& h.absolutePos(p(7, 3, 9)).equals(reaches.station()), "round the bend into the station: " + reaches);
		pipe(h, p(12, 3, 10), Direction.Axis.Z, false);
		h.setBlock(p(12, 2, 9), Blocks.STONE);
		player.setShiftKeyDown(true);
		GT.click(h, player, p(12, 2, 9), Direction.UP, 1, ModAccelerator.BENDING_MAGNET.asStack());
		player.setShiftKeyDown(false);
		BlockState left = h.getBlockState(p(12, 3, 9));
		h.assertTrue(left.is(ModAccelerator.BENDING_MAGNET.get())
			&& left.getValue(BendingMagnetBlock.CORNER) == BendingMagnetBlock.Corner.of(Direction.SOUTH, Direction.WEST),
			"placed sneaking, it turns it left: " + left);
		h.succeed();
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
