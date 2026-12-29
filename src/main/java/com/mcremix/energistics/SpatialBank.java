package com.mcremix.energistics;

import java.util.List;

import appeng.api.config.Actionable;
import appeng.api.config.PowerMultiplier;
import appeng.api.implementations.items.ISpatialStorageCell;
import appeng.api.networking.IGrid;
import appeng.api.networking.energy.IEnergyService;
import appeng.api.networking.events.GridSpatialEvent;
import appeng.api.networking.spatial.ISpatialService;
import appeng.blockentity.spatial.SpatialIOPortBlockEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;

/**
 * A Spatial IO Port's own store of power (0.166.0). To fold a room away takes 33,750 AE at the least, and six million for
 * one sixteen blocks across, out of the network all at once; networks kept that in Energy Cells, which are gone
 * ({@link Retired}), and without them the smallest room would never go. So the port saves up for itself: while it has a cell
 * to fill and a frame of pylons round a room, it takes what its network can spare until it has the price of that room, and
 * keeps it until it is spent. Folding a room is still a matter of how much power there is, now over time: through one Energy
 * Acceptor the smallest room takes a few seconds, and one of sixteen two or three minutes.
 */
public final class SpatialBank {
	/** What a {@link SpatialIOPortBlockEntity} keeps, added to it by {@code SpatialIOPortBlockEntityMixin}. */
	public interface Holder {
		double esoterra_core$banked();

		void esoterra_core$bank(double power);
	}

	/** The share of what a network can store that a port leaves in it for everything else. */
	private static final double LEFT = 0.5;

	private SpatialBank() {}

	public static double of(SpatialIOPortBlockEntity port) {
		return ((Holder) port).esoterra_core$banked();
	}

	/** Each tick of a network: each of its ports that has a room to fold saves toward it. */
	public static void save(IGrid grid, List<SpatialIOPortBlockEntity> ports) {
		if (ports.isEmpty())
			return;
		ISpatialService room = grid.getSpatialService();
		if (!room.isValidRegion())
			return;
		IEnergyService energy = grid.getEnergyService();
		for (SpatialIOPortBlockEntity port : ports) {
			double wants = room.requiredPower() - of(port);
			if (wants <= 0 || port.isRemoved() || !port.getMainNode().isActive() || cell(port).isEmpty())
				continue;
			// what it could take out, as the service's own count of its power only hears of what comes in every 90 ticks
			double most = energy.getMaxStoredPower(),
				spare = energy.extractAEPower(most, Actionable.SIMULATE, PowerMultiplier.ONE) - most * LEFT;
			if (spare <= 0)
				return;
			double had = energy.extractAEPower(PowerMultiplier.CONFIG.divide(Math.min(spare,
				PowerMultiplier.CONFIG.multiply(wants))), Actionable.MODULATE, PowerMultiplier.CONFIG);
			if (had > 0) {
				((Holder) port).esoterra_core$bank(of(port) + had);
				port.setChanged();
			}
		}
	}

	/** Folds the room away, or out again, as the port does it, but paid for out of what the port has saved. */
	public static void fold(SpatialIOPortBlockEntity port) {
		ItemStack cell = cell(port);
		if (cell.isEmpty() || !port.getInternalInventory().getStackInSlot(1).isEmpty()
			|| !(port.getLevel() instanceof ServerLevel level) || !port.getMainNode().isActive())
			return;
		port.getMainNode().ifPresent((grid, node) -> {
			ISpatialService room = grid.getSpatialService();
			double price = room.requiredPower();
			if (!room.isValidRegion() || of(port) < price * 0.999)
				return;
			if (grid.postEvent(new GridSpatialEvent(level, port.getBlockPos(), price)).isTransitionPrevented())
				return;
			if (((ISpatialStorageCell) cell.getItem()).doSpatialTransition(cell, level, room.getMin(), room.getMax(),
				node.getOwningPlayerId())) {
				((Holder) port).esoterra_core$bank(Math.max(0, of(port) - price));
				port.getInternalInventory().setItemDirect(0, ItemStack.EMPTY);
				port.getInternalInventory().setItemDirect(1, cell);
			}
		});
	}

	/** The spatial cell waiting to be filled, or nothing. */
	private static ItemStack cell(SpatialIOPortBlockEntity port) {
		ItemStack cell = port.getInternalInventory().getStackInSlot(0);
		return cell.getItem() instanceof ISpatialStorageCell spatial && spatial.isSpatialStorage(cell) ? cell
			: ItemStack.EMPTY;
	}
}
