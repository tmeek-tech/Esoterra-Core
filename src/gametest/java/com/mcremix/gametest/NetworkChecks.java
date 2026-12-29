package com.mcremix.gametest;

import static com.mcremix.gametest.EnergisticsChecks.add;
import static com.mcremix.gametest.EnergisticsChecks.id;
import static com.mcremix.gametest.GT.p;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.patryk3211.powergrid.collections.ModdedBlocks;

import com.mcremix.McRemix;
import com.mcremix.colour.NewColour;
import com.mcremix.energistics.CableColours;
import com.mcremix.energistics.Energistics;
import com.mcremix.energistics.EnergyAcceptorBlock;
import com.mcremix.energistics.EnergyAcceptorBlockEntity;
import com.mcremix.energistics.SpatialBank;
import com.mcremix.moon.Moon;
import com.mcremix.registry.ModEnergistics;

import appeng.api.config.Actionable;
import appeng.api.features.P2PTunnelAttunement;
import appeng.api.networking.IGrid;
import appeng.api.networking.IGridNode;
import appeng.api.networking.security.IActionSource;
import appeng.api.parts.IPart;
import appeng.api.parts.IPartItem;
import appeng.api.parts.PartHelper;
import appeng.api.stacks.AEItemKey;
import appeng.api.storage.StorageCells;
import appeng.api.storage.StorageHelper;
import appeng.api.util.AEColor;
import appeng.blockentity.misc.ChargerBlockEntity;
import appeng.blockentity.misc.PaintSplotchesBlockEntity;
import appeng.blockentity.misc.VibrationChamberBlockEntity;
import appeng.blockentity.spatial.SpatialIOPortBlockEntity;
import appeng.blockentity.storage.DriveBlockEntity;
import appeng.core.definitions.AEItems;
import appeng.core.definitions.AEParts;
import appeng.core.definitions.ColoredItemDefinition;
import appeng.helpers.Splotch;
import appeng.items.tools.powered.ColorApplicatorItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestFunction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * An Applied Energistics network as it runs in Esoterra: on Power Grid's current through this mod's Energy Acceptor
 * (0.166.0; Taran, 2026-12-29: "Change the energy accepter so that it takes power from Power Grid"), without Energy Cells
 * ("Remove the crystal resonance generator, energy cells, fluid cells, and sky stone tank"), and in every colour ("Also add
 * cables and paint balls in every new color"). Names that mod's classes, as {@link EnergisticsChecks} does.
 */
final class NetworkChecks {
	private NetworkChecks() {}

	static void addTo(List<TestFunction> tests) {
		add(tests, "energyacceptorfeedsanetwork", 600, NetworkChecks::anEnergyAcceptorFeedsANetwork);
		add(tests, "acceptordrawsnomorethanitcan", 600, NetworkChecks::anAcceptorDrawsNoMoreThanItCan);
		add(tests, "capacitorscoverabusymoment", 200, NetworkChecks::itsCapacitorsCoverABusyMoment);
		add(tests, "acceptordropsitself", 20, NetworkChecks::anAcceptorDropsItself);
		add(tests, "spatialportsavesupforaroom", 800, NetworkChecks::aSpatialPortSavesUpForARoom);
		add(tests, "vibrationchamberneedsair", 200, NetworkChecks::aVibrationChamberNeedsAir);
		add(tests, "tunnelstaketheirkindfromourpipes", 20, NetworkChecks::tunnelsTakeTheirKindFromOurPipes);
		add(tests, "everycolourhascablesandpaint", 100, NetworkChecks::everyColourHasItsCablesAndPaint);
		add(tests, "colourskeepnetworksapart", 200, NetworkChecks::coloursKeepNetworksApart);
		add(tests, "applicatorpaintsinthenewcolours", 40, NetworkChecks::anApplicatorPaintsInTheNewColours);
		add(tests, "paintkeepsitscolour", 20, NetworkChecks::paintKeepsItsColour);
	}

	private static Item its(String item) {
		Item there = ForgeRegistries.ITEMS.getValue(Energistics.id(item));
		if (there == null || there == Items.AIR)
			throw new IllegalStateException("Applied Energistics has no " + item);
		return there;
	}

	/** An Energy Acceptor, wired or not. */
	private static EnergyAcceptorBlockEntity acceptor(GameTestHelper h, BlockPos at) {
		h.setBlock(at, ModEnergistics.ENERGY_ACCEPTOR.get());
		return (EnergyAcceptorBlockEntity) h.getBlockEntity(at);
	}

	private static IGrid grid(GameTestHelper h, IGridNode node, String whose) {
		h.assertTrue(node != null && node.isActive() | node.getGrid() != null, "waiting for " + whose + " to join a network");
		return node.getGrid();
	}

	// ------------------------------------------------------------------------------------------------ power

	/**
	 * Current from Power Grid runs a network: wired up (either way round, as it has a rectifier), an Energy Acceptor lights
	 * up and feeds the drive on one side of it and the Charger on the other, which charges a crystal; and once everything is
	 * full it draws next to nothing.
	 */
	private static void anEnergyAcceptorFeedsANetwork(GameTestHelper h) {
		BlockPos at = p(7, 2, 5), source = p(7, 2, 11);
		EnergyAcceptorBlockEntity acceptor = acceptor(h, at);
		h.setBlock(at.east(), Energistics.block("drive"));
		h.setBlock(at.west(), Energistics.block("charger"));
		var charger = (ChargerBlockEntity) h.getBlockEntity(at.west());
		var drive = (DriveBlockEntity) h.getBlockEntity(at.east());
		charger.getInternalInventory().setItemDirect(0, new ItemStack(its("certus_quartz_crystal")));
		ElectrolysisTests.source(h, source, 120);
		ElectrolysisTests.wire(h, source, 0, at, 1); // backwards
		ElectrolysisTests.wire(h, source, 1, at, 0);
		double[] most = { 0 };
		h.onEachTick(() -> most[0] = Math.max(most[0], acceptor.watts()));
		h.startSequence()
			.thenWaitUntil(() -> {
				IGrid grid = grid(h, drive.getMainNode().getNode(), "the drive");
				h.assertTrue(grid == acceptor.getGridNode(Direction.EAST).getGrid()
					&& grid == charger.getMainNode().getGrid(), "the three should be one network");
				h.assertTrue(grid.getEnergyService().isNetworkPowered() && acceptor.fed() > 0
					&& h.getBlockState(at).getValue(EnergyAcceptorBlock.LIT), "waiting for it to be fed: " + acceptor.watts()
						+ " W at " + acceptor.volts() + " V, " + acceptor.fed() + " AE/t");
				h.assertTrue(Math.abs(acceptor.volts() - 120) < 15, "it should read about 120 V, reads " + acceptor.volts());
			})
			.thenWaitUntil(() -> h.assertTrue(charger.getInternalInventory().getStackInSlot(0)
				.is(its("charged_certus_quartz_crystal")), "waiting for the Charger, which has "
					+ charger.getInternalInventory().getStackInSlot(0) + " and " + charger.getInternalCurrentPower() + " AE"))
			.thenWaitUntil(() -> h.assertTrue(acceptor.watts() < 5 && acceptor.getAECurrentPower() > 3900,
				"waiting for it to be full and draw next to nothing: " + acceptor.watts() + " W, holds "
					+ acceptor.getAECurrentPower() + " AE"))
			.thenExecute(() -> h.assertTrue(most[0] > 25 && most[0] < 60, "it should have filled its 4,000 AE over a second or "
				+ "two, at some 40 W, drew " + most[0] + " W at most"))
			.thenSucceed();
	}

	/**
	 * On a low voltage it draws only what its terminals carry, however much its network has room for; once that is full, it
	 * turns each watt it still draws into 5 AE a tick. With no wires at all it stays dark.
	 */
	private static void anAcceptorDrawsNoMoreThanItCan(GameTestHelper h) {
		BlockPos low = p(3, 2, 5), alone = p(11, 2, 5), source = p(3, 2, 9);
		EnergyAcceptorBlockEntity fed = acceptor(h, low), dark = acceptor(h, alone);
		for (int i = 1; i <= 5; i++) // room for 8,000 AE each: a second's worth of that is 400 W, and 33 A at 12 V
			h.setBlock(low.east(i), Energistics.block("controller"));
		ElectrolysisTests.source(h, source, 12);
		ElectrolysisTests.wire(h, source, 0, low, 0);
		ElectrolysisTests.wire(h, source, 1, low, 1);
		h.assertTrue(Math.abs(EnergyAcceptorBlockEntity.perWatt() - 5) < .01, "a watt should give 5 AE a tick, gives "
			+ EnergyAcceptorBlockEntity.perWatt());
		double[] most = { 0 };
		h.onEachTick(() -> most[0] = Math.max(most[0], fed.volts() > 1 ? fed.watts() / fed.volts() : 0));
		h.startSequence()
			.thenWaitUntil(() -> h.assertTrue(fed.getAECurrentPower() > 3950 && fed.need() < 20, "waiting for its network to fill, "
				+ "it asks for " + fed.need() + " W and holds " + fed.getAECurrentPower() + " AE"))
			// what it says it gives is an average, which trails the watts until the last of the room is filled
			.thenWaitUntil(() -> h.assertTrue(fed.fed() > 10 && Math.abs(fed.fed() - fed.watts() * 5) < fed.fed() * .03,
				"waiting for it to settle at 5 AE a watt: " + fed.watts() + " W, gives " + fed.fed() + " AE a tick"))
			.thenExecute(() -> {
				h.assertTrue(most[0] > 20 && most[0] <= EnergyAcceptorBlockEntity.MOST_AMPS * 1.05,
					"at 12 V it should have drawn all the current it can and no more, drew " + most[0] + " A");
				h.assertTrue(dark.watts() == 0 && dark.fed() == 0 && !h.getBlockState(alone).getValue(EnergyAcceptorBlock.LIT),
					"with no wires it should give nothing, draws " + dark.watts() + " W");
			})
			.thenSucceed();
	}

	/**
	 * What Energy Cells did for a small network its two capacitors do: with the wires cut, a double chest of full stacks
	 * still goes into storage in one go, at an AE for each thing, and the network stays up. They keep their charge through a
	 * load.
	 */
	private static void itsCapacitorsCoverABusyMoment(GameTestHelper h) {
		BlockPos at = p(5, 2, 5);
		EnergyAcceptorBlockEntity acceptor = acceptor(h, at);
		h.setBlock(at.east(), Energistics.block("drive"));
		var drive = (DriveBlockEntity) h.getBlockEntity(at.east());
		drive.getInternalInventory().setItemDirect(0, new ItemStack(its("item_storage_cell_1k")));
		h.assertTrue(acceptor.injectAEPower(5000, Actionable.MODULATE) == 1000, "they should hold 4,000 AE");
		h.startSequence()
			.thenWaitUntil(() -> h.assertTrue(grid(h, drive.getMainNode().getNode(), "the drive").getEnergyService()
				.isNetworkPowered(), "waiting for the network to come up on them"))
			.thenExecuteAfter(5, () -> {
				IGrid grid = drive.getMainNode().getGrid();
				long in = StorageHelper.poweredInsert(grid.getEnergyService(), grid.getStorageService().getInventory(),
					AEItemKey.of(Items.COBBLESTONE), 54 * 64, IActionSource.empty(), Actionable.MODULATE);
				h.assertTrue(in == 54 * 64, "a double chest of cobblestone should go in, " + in + " did");
			})
			.thenExecuteAfter(20, () -> {
				h.assertTrue(drive.getMainNode().getGrid().getEnergyService().isNetworkPowered(), "the network should stay up");
				double left = acceptor.getAECurrentPower();
				h.assertTrue(left > 50 && left < 600, "they should have paid for it, and have some left: " + left);
				CompoundTag saved = acceptor.saveWithoutMetadata();
				BlockPos fresh = p(11, 2, 11);
				EnergyAcceptorBlockEntity loaded = acceptor(h, fresh);
				loaded.load(saved);
				h.assertTrue(Math.abs(loaded.getAECurrentPower() - left) < .01, "they should keep " + left + " AE through a load, "
					+ "keep " + loaded.getAECurrentPower());
			})
			.thenSucceed();
	}

	/** Mined with a pickaxe it comes away whole, and it is one of what a pickaxe is for. */
	private static void anAcceptorDropsItself(GameTestHelper h) {
		BlockPos at = p(5, 2, 5);
		acceptor(h, at);
		ItemStack pickaxe = new ItemStack(Items.IRON_PICKAXE);
		h.assertTrue(pickaxe.isCorrectToolForDrops(h.getBlockState(at)), "an iron pickaxe should be the tool for it");
		List<ItemStack> drops = GT.breakWith(h, at, pickaxe);
		h.assertTrue(drops.size() == 1 && drops.get(0).is(ModEnergistics.ENERGY_ACCEPTOR.get().asItem())
			&& drops.get(0).getCount() == 1, "it should drop itself, drops " + drops);
		h.succeed();
	}

	/**
	 * With no Energy Cells to keep the price of a room in, a Spatial IO Port saves it up itself, leaving its network half of
	 * what it can store; then a signal folds the room away, cell and all, and the price is spent.
	 */
	private static void aSpatialPortSavesUpForARoom(GameTestHelper h) {
		// a room two blocks each way, a corner of pylons round it: along the bottom, up one edge and along the other side
		BlockPos port = p(3, 2, 4), corner = p(4, 2, 4);
		ItemLike cable = AEParts.COVERED_CABLE.item(AEColor.TRANSPARENT);
		PartHelper.setPart(h.getLevel(), h.absolutePos(corner), null, null, (IPartItem<?>) cable);
		for (int i = 1; i <= 3; i++)
			for (BlockPos pylon : List.of(corner.east(i), corner.above(i), corner.south(i)))
				h.setBlock(pylon, Energistics.block("spatial_pylon"));
		BlockPos inside = p(5, 3, 5);
		h.setBlock(inside, Blocks.GOLD_BLOCK);
		h.setBlock(port, Energistics.block("spatial_io_port"));
		EnergyAcceptorBlockEntity acceptor = acceptor(h, corner.north());
		var io = (SpatialIOPortBlockEntity) h.getBlockEntity(port);
		ItemStack cell = new ItemStack(its("spatial_storage_cell_2"));
		BlockPos source = p(4, 2, 11);
		ElectrolysisTests.source(h, source, 250);
		ElectrolysisTests.wire(h, source, 0, corner.north(), 0);
		ElectrolysisTests.wire(h, source, 1, corner.north(), 1);
		double[] price = { 0 };
		h.startSequence()
			.thenWaitUntil(() -> {
				var room = grid(h, io.getMainNode().getNode(), "the port").getSpatialService();
				h.assertTrue(room.isValidRegion() && io.getMainNode().isActive(), "waiting for the pylons to frame a room and "
					+ "the network to come up on " + acceptor.watts() + " W");
				price[0] = room.requiredPower();
				h.assertTrue(price[0] > 10_000, "a room should cost more than a network holds, costs " + price[0]);
			})
			.thenExecuteAfter(40, () -> {
				h.assertTrue(SpatialBank.of(io) == 0, "with no cell in it, it should save nothing, has " + SpatialBank.of(io));
				io.getInternalInventory().setItemDirect(0, cell);
			})
			.thenExecuteAfter(40, () -> {
				double saved = SpatialBank.of(io);
				h.assertTrue(saved > 0 && saved < price[0], "it should have begun to save, has " + saved + " of " + price[0]);
				h.setBlock(port.above(), Blocks.REDSTONE_BLOCK); // too soon
			})
			.thenExecuteAfter(10, () -> {
				h.assertTrue(h.getBlockState(inside).is(Blocks.GOLD_BLOCK), "nothing should go before it is paid for");
				h.setBlock(port.above(), Blocks.AIR);
			})
			.thenWaitUntil(() -> {
				h.assertTrue(io.getMainNode().getGrid().getEnergyService().isNetworkPowered()
					&& acceptor.getAECurrentPower() > EnergyAcceptorBlockEntity.STORE * .4,
					"it should leave the network half its power, leaves " + acceptor.getAECurrentPower());
				h.assertTrue(SpatialBank.of(io) >= price[0] * .999, "waiting for it to save " + price[0] + ", has "
					+ SpatialBank.of(io));
			})
			.thenExecute(() -> {
				CompoundTag saved = io.saveWithoutMetadata();
				h.assertTrue(saved.getDouble("esoterra_core:Banked") == SpatialBank.of(io), "it should keep it through a load");
				h.setBlock(port.above(), Blocks.REDSTONE_BLOCK);
			})
			.thenWaitUntil(() -> h.assertTrue(h.getBlockState(inside).isAir()
				&& io.getInternalInventory().getStackInSlot(0).isEmpty()
				&& io.getInternalInventory().getStackInSlot(1).is(cell.getItem()), "waiting for the room to go into the cell"))
			.thenExecute(() -> h.assertTrue(SpatialBank.of(io) < price[0] * .1, "its price should be spent, "
				+ SpatialBank.of(io) + " is left"))
			.thenSucceed();
	}

	/** Coal burns in its Vibration Chamber on Earth, and on the moon, where nothing does, it stays coal. */
	private static void aVibrationChamberNeedsAir(GameTestHelper h) {
		ServerLevel moon = h.getLevel().getServer().getLevel(Moon.LEVEL);
		h.assertTrue(moon != null, "the moon should be there");
		BlockPos here = p(4, 2, 4), there = MoonTests.above(h, moon);
		h.setBlock(here, Energistics.block("vibration_chamber"));
		moon.setBlockAndUpdate(there, Energistics.block("vibration_chamber").defaultBlockState());
		var lit = (VibrationChamberBlockEntity) h.getBlockEntity(here);
		var out = (VibrationChamberBlockEntity) moon.getBlockEntity(there);
		lit.getInternalInventory().setItemDirect(0, new ItemStack(Items.COAL, 4));
		out.getInternalInventory().setItemDirect(0, new ItemStack(Items.COAL, 4));
		h.startSequence()
			.thenWaitUntil(() -> h.assertTrue(lit.getRemainingFuelTicks() > 0 && out.getMainNode().isReady(),
				"waiting for the one on Earth to light and the one on the moon to start: " + lit.getRemainingFuelTicks()))
			.thenExecuteAfter(40, () -> {
				ItemStack left = out.getInternalInventory().getStackInSlot(0).copy();
				double burning = out.getRemainingFuelTicks();
				MoonTests.leave(moon, there);
				h.assertTrue(left.is(Items.COAL) && left.getCount() == 4 && burning <= 0,
					"nothing should burn on the moon, " + left + " is left and " + burning + " burning");
			})
			.thenSucceed();
	}

	/** A P2P Tunnel touched with a pipe, a funnel, a Device Connector or an Energy Acceptor carries what those do. */
	private static void tunnelsTakeTheirKindFromOurPipes(GameTestHelper h) {
		Map.of("create:fluid_pipe", "fluid", "esoterra_core:steel_fluid_pipe", "fluid", "esoterra_core:pvc_pipe", "fluid",
			"powergrid:device_connector", "fe", "esoterra_core:energy_acceptor", "fe", "create:andesite_funnel", "item",
			"create:chute", "item").forEach((touched, kind) -> {
				ItemStack with = new ItemStack(ForgeRegistries.ITEMS.getValue(new ResourceLocation(touched)));
				h.assertTrue(!with.isEmpty(), "there should be " + touched);
				ItemStack tunnel = P2PTunnelAttunement.getTunnelPartByTriggerItem(with);
				h.assertTrue(id(tunnel).equals(Energistics.id(kind + "_p2p_tunnel")), touched + " makes it " + tunnel);
			});
		h.assertTrue(id(P2PTunnelAttunement.getTunnelPartByTriggerItem(ModdedBlocks.DEVICE_CONNECTOR.asStack()))
			.equals(Energistics.id("fe_p2p_tunnel")), "a Device Connector should still make it Forge Energy's");
		h.succeed();
	}

	// ------------------------------------------------------------------------------------------------ colours

	private static final Map<String, ColoredItemDefinition<?>> CABLES = Map.of("glass_cable", AEParts.GLASS_CABLE,
		"covered_cable", AEParts.COVERED_CABLE, "smart_cable", AEParts.SMART_CABLE, "covered_dense_cable",
		AEParts.COVERED_DENSE_CABLE, "smart_dense_cable", AEParts.SMART_DENSE_CABLE);

	private static AEColor of(NewColour colour) {
		return AEColor.fromDye(colour.dye());
	}

	private static Item dye(NewColour colour) {
		return ForgeRegistries.ITEMS.getValue(McRemix.asResource(colour.id + "_dye"));
	}

	/** What eight of one thing round another make. */
	private static ItemStack ring(GameTestHelper h, ItemLike eight, ItemLike middle) {
		return GT.craft(h, eight, eight, eight, eight, middle, eight, eight, eight, eight);
	}

	/**
	 * Each of this mod's sixteen colours has all five kinds of cable, plain paint and glowing paint, crafted as that mod
	 * crafts its own; a bucket of water washes a cable plain again, so each is in its kind's tag; and no two of the
	 * thirty-three colours share a name or an id.
	 */
	private static void everyColourHasItsCablesAndPaint(GameTestHelper h) {
		h.assertTrue(AEColor.values().length == 33, "sixteen of its, sixteen of ours and plain fluix, are "
			+ AEColor.values().length);
		Set<String> names = new HashSet<>(), prefixes = new HashSet<>();
		for (AEColor colour : AEColor.values())
			h.assertTrue(names.add(colour.translationKey) && prefixes.add(colour.registryPrefix), "two are " + colour);
		List<String> wrong = new ArrayList<>();
		for (NewColour colour : NewColour.values()) {
			AEColor its = of(colour);
			h.assertTrue(its.dye == colour.dye() && its.registryPrefix.equals(colour.id)
				&& its.translationKey.equals(CableColours.key(colour)), colour + " is " + its);
			CABLES.forEach((kind, all) -> {
				Item cable = all.item(its), plain = all.item(AEColor.TRANSPARENT);
				if (!ForgeRegistries.ITEMS.getKey(cable).equals(Energistics.id(colour.id + "_" + kind)))
					wrong.add(ForgeRegistries.ITEMS.getKey(cable) + " is " + colour.id + "'s " + kind);
				ItemStack made = ring(h, plain, dye(colour));
				if (!made.is(cable) || made.getCount() != 8)
					wrong.add("eight " + kind + " round " + colour.id + " dye make " + made);
				ItemStack washed = GT.craft(h, cable, Items.WATER_BUCKET);
				if (!washed.is(plain) || washed.getCount() != 1)
					wrong.add(colour.id + " " + kind + " washes to " + washed);
			});
			ItemStack paint = ring(h, its("matter_ball"), dye(colour));
			if (!paint.is(AEItems.COLORED_PAINT_BALL.item(its)) || paint.getCount() != 8)
				wrong.add("matter balls round " + colour.id + " dye make " + paint);
			ItemStack glowing = ring(h, AEItems.COLORED_PAINT_BALL.item(its), Items.GLOWSTONE_DUST);
			if (!glowing.is(AEItems.COLORED_LUMEN_PAINT_BALL.item(its)) || glowing.getCount() != 8)
				wrong.add(colour.id + " paint balls round glowstone make " + glowing);
		}
		h.assertTrue(wrong.isEmpty(), wrong.size() + " wrong: " + wrong);
		h.succeed();
	}

	private static IPart cable(GameTestHelper h, BlockPos at) {
		return PartHelper.getPart(h.getLevel(), h.absolutePos(at), null);
	}

	/** A Color Applicator, charged, with eight of a paint ball, dye or snowball in it, and set to paint with it. */
	private static ItemStack applicator(ItemLike paint) {
		ItemStack applicator = new ItemStack(its("color_applicator"));
		var item = (ColorApplicatorItem) applicator.getItem();
		item.injectAEPower(applicator, item.getAEMaxPower(applicator), Actionable.MODULATE);
		StorageCells.getCellInventory(applicator, null).insert(AEItemKey.of(paint), 8, Actionable.MODULATE, IActionSource.empty());
		item.setActiveColor(applicator, item.getActiveColor(applicator));
		return applicator;
	}

	/**
	 * Plum cable and orchid cable side by side are two networks, as any two colours are, and plain fluix joins either; and
	 * the orchid one, painted plum where it lies, joins the plum.
	 */
	private static void coloursKeepNetworksApart(GameTestHelper h) {
		BlockPos plum = p(4, 2, 5), orchid = p(5, 2, 5), fluix = p(6, 2, 5);
		Map.of(plum, of(NewColour.PLUM), orchid, of(NewColour.ORCHID), fluix, AEColor.TRANSPARENT).forEach((at, colour) ->
			PartHelper.setPart(h.getLevel(), h.absolutePos(at), null, null, (IPartItem<?>) AEParts.SMART_CABLE.item(colour)));
		h.startSequence()
			.thenExecuteAfter(10, () -> {
				IGrid ours = grid(h, cable(h, plum).getGridNode(), "the plum cable"),
					other = grid(h, cable(h, orchid).getGridNode(), "the orchid cable");
				h.assertTrue(ours != other, "plum and orchid should not join");
				h.assertTrue(other == cable(h, fluix).getGridNode().getGrid(), "orchid and fluix should");
				GT.click(h, GT.player(h, p(5, 2, 2)), orchid, Direction.NORTH, .5, applicator(AEItems.COLORED_PAINT_BALL
					.item(of(NewColour.PLUM))));
				h.assertTrue(id(new ItemStack(cable(h, orchid).getPartItem().asItem())).equals(Energistics.id("plum_smart_cable")),
					"it should be painted plum, is " + cable(h, orchid).getPartItem());
			})
			.thenExecuteAfter(10, () -> {
				IGrid ours = grid(h, cable(h, plum).getGridNode(), "the plum cable");
				h.assertTrue(ours == cable(h, orchid).getGridNode().getGrid() && ours == cable(h, fluix).getGridNode().getGrid(),
					"painted, all three should be one network");
			})
			.thenSucceed();
	}

	/**
	 * A Color Applicator paints what comes in every colour, that mod's sixteen or this one's: wool and glass panes into the
	 * new colours, out of them and back to plain, a pane keeping its shape.
	 */
	private static void anApplicatorPaintsInTheNewColours(GameTestHelper h) {
		record Paint(Block from, ItemLike with, Block to) {}
		Block pane = ForgeRegistries.BLOCKS.getValue(McRemix.asResource("plum_stained_glass_pane")),
			wool = ForgeRegistries.BLOCKS.getValue(McRemix.asResource("teal_wool")),
			glass = ForgeRegistries.BLOCKS.getValue(McRemix.asResource("ochre_stained_glass"));
		List<Paint> paints = List.of(new Paint(Blocks.RED_STAINED_GLASS_PANE, dye(NewColour.PLUM), pane),
			new Paint(Blocks.GLASS_PANE, AEItems.COLORED_PAINT_BALL.item(of(NewColour.PLUM)), pane),
			new Paint(pane, Items.SNOWBALL, Blocks.GLASS_PANE), new Paint(pane, Items.RED_DYE, Blocks.RED_STAINED_GLASS_PANE),
			new Paint(Blocks.WHITE_WOOL, dye(NewColour.TEAL), wool), new Paint(wool, Items.LIME_DYE, Blocks.LIME_WOOL),
			new Paint(Blocks.GLASS, dye(NewColour.OCHRE), glass), new Paint(Blocks.WHITE_WOOL, Items.LIME_DYE, Blocks.LIME_WOOL));
		TestPlayer player = GT.player(h, p(7, 2, 2));
		List<String> wrong = new ArrayList<>();
		for (int i = 0; i < paints.size(); i++) {
			Paint paint = paints.get(i);
			BlockPos at = p(2 + 2 * (i % 6), 2, 5 + 3 * (i / 6));
			BlockState from = paint.from.defaultBlockState();
			boolean flat = from.hasProperty(IronBarsBlock.EAST);
			if (flat) {
				h.setBlock(at.east(), Blocks.STONE);
				from = from.setValue(IronBarsBlock.EAST, true);
			}
			h.setBlock(at, from);
			GT.click(h, player, at, Direction.NORTH, .5, applicator(paint.with));
			BlockState now = h.getBlockState(at);
			if (!now.is(paint.to) || flat && !now.getValue(IronBarsBlock.EAST))
				wrong.add(paint.with.asItem() + " on " + paint.from + " makes " + now);
		}
		h.assertTrue(wrong.isEmpty(), wrong.size() + " wrong: " + wrong);
		h.succeed();
	}

	/** Paint thrown at a wall keeps its colour, and whether it glows, when it is saved and sent, whichever colour it is. */
	private static void paintKeepsItsColour(GameTestHelper h) {
		BlockPos at = p(5, 2, 5);
		h.setBlock(at.below(), Blocks.STONE);
		for (AEColor colour : AEColor.VALID_COLORS)
			for (boolean glows : new boolean[] { false, true }) {
				h.setBlock(at, Blocks.AIR);
				h.setBlock(at, Energistics.block("paint"));
				var paint = (PaintSplotchesBlockEntity) h.getBlockEntity(at);
				paint.addBlot(new ItemStack((glows ? AEItems.COLORED_LUMEN_PAINT_BALL : AEItems.COLORED_PAINT_BALL).item(colour)),
					Direction.DOWN, new Vec3(.3, 0, .6));
				paint.addBlot(new ItemStack(AEItems.COLORED_PAINT_BALL.item(AEColor.WHITE)), Direction.DOWN, new Vec3(.7, 0, .2));
				var loaded = new PaintSplotchesBlockEntity(paint.getType(), paint.getBlockPos(), paint.getBlockState());
				loaded.load(paint.saveWithoutMetadata());
				List<Splotch> dots = new ArrayList<>(loaded.getDots());
				h.assertTrue(dots.size() == 2 && dots.get(0).getColor() == colour && dots.get(0).isLumen() == glows
					&& dots.get(0).getSide() == Direction.DOWN && dots.get(1).getColor() == AEColor.WHITE && !dots.get(1).isLumen(),
					(glows ? "glowing " : "") + colour + " comes back as " + dots.stream().map(d -> d.getColor() + " "
						+ d.isLumen() + " " + d.getSide()).toList());
			}
		h.succeed();
	}
}
