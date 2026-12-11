package com.mcremix.flow;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

import com.mcremix.McRemix;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * What the electrolyte in each pair of tanks holds (0.125.0, card 41's pick: "their electrolyte the charge"). It is kept
 * with the level, not with the Flow Cells between the tanks, so every cell on the same two tanks draws on one charge,
 * and a cell taken away leaves the charge in the tanks for the next one set between them.
 * <p>
 * A pair is its two tanks, by where their controllers are, the negative side's first. What a pair can hold is worked
 * out by its cells as they look at their tanks ({@link FlowCellBlockEntity}): 120 Wh a bucket on each side, the smaller
 * side counting. A tank two pairs draw on (cells set the other way round, or a row of cells and tanks) is split evenly
 * between them; which pairs draw on a tank, and which cells make up a pair, is only kept while their cells are loaded
 * and looking, so it needs no saving.
 */
public class FlowCharges extends SavedData {
	public static final String NAME = McRemix.ID + "_flow_charges";
	/** Ticks a pair or a cell still counts after its cell last looked at its tanks. */
	public static final int SEEN_FOR = 40;

	/** The two tanks a cell sits between: the negative side's, then the positive side's. */
	public record Pair(BlockPos negative, BlockPos positive) {}

	/** What a pair's electrolyte holds, in joules, and the most it can, as its cells last found. */
	public static final class Charge {
		private double energy, capacity;

		public double energy() {
			return energy;
		}

		public double capacity() {
			return capacity;
		}

		/** How full it is, 0 to 1; 0 with no room at all. */
		public double fill() {
			return capacity > 0 ? Math.min(1, energy / capacity) : 0;
		}

		/** Charged (joules over 0) or drawn on (under 0), never past full or empty. */
		public void add(double joules) {
			set(energy + joules);
		}

		public void set(double joules) {
			energy = Math.max(0, Math.min(capacity, joules));
		}

		/** The most it can now hold: less electrolyte, or a tank newly shared, takes what no longer fits. */
		public void cap(double joules) {
			capacity = Math.max(0, joules);
			set(energy);
		}
	}

	private final Map<Pair, Charge> charges = new HashMap<>();
	/** Not saved: for each tank, the pairs whose cells last looked at it, and when. */
	private final Map<BlockPos, Map<Pair, Long>> pairsOn = new HashMap<>();
	/** Not saved: for each pair, its cells, and when each last looked at its tanks. */
	private final Map<Pair, Map<BlockPos, Long>> cellsOn = new HashMap<>();

	public static FlowCharges of(ServerLevel level) {
		return level.getDataStorage().computeIfAbsent(FlowCharges::load, FlowCharges::new, NAME);
	}

	/** The charge in a pair of tanks, empty if nothing has been charged in them yet. */
	public Charge charge(Pair pair) {
		return charges.computeIfAbsent(pair, p -> new Charge());
	}

	/** The charge in a pair of tanks if there is any, without starting one. */
	public Charge peek(Pair pair) {
		return charges.get(pair);
	}

	/**
	 * Notes that a pair draws on a tank, now, and says how many pairs do: the tank's electrolyte is split between them.
	 * Pairs not looked at for {@link #SEEN_FOR} ticks are forgotten.
	 */
	public int shares(BlockPos tank, Pair pair, long now) {
		return seen(pairsOn.computeIfAbsent(tank, t -> new HashMap<>()), pair, now);
	}

	/** Notes that a cell is one of a pair's, now, and says how many cells the pair has. */
	public int cells(Pair pair, BlockPos cell, long now) {
		return seen(cellsOn.computeIfAbsent(pair, p -> new HashMap<>()), cell.immutable(), now);
	}

	private static <K> int seen(Map<K, Long> seen, K key, long now) {
		seen.put(key, now);
		for (Iterator<Long> at = seen.values().iterator(); at.hasNext();)
			if (at.next() < now - SEEN_FOR)
				at.remove();
		return seen.size();
	}

	// ---------------------------------------------------------------------------------------------- saving

	@Override
	public CompoundTag save(CompoundTag tag) {
		ListTag list = new ListTag();
		charges.forEach((pair, charge) -> {
			if (charge.energy <= 0)
				return;
			CompoundTag entry = new CompoundTag();
			entry.putLong("Negative", pair.negative().asLong());
			entry.putLong("Positive", pair.positive().asLong());
			entry.putDouble("Energy", charge.energy);
			entry.putDouble("Capacity", charge.capacity);
			list.add(entry);
		});
		tag.put("Charges", list);
		return tag;
	}

	public static FlowCharges load(CompoundTag tag) {
		FlowCharges charges = new FlowCharges();
		for (Tag element : tag.getList("Charges", Tag.TAG_COMPOUND)) {
			CompoundTag entry = (CompoundTag) element;
			Charge charge = charges.charge(new Pair(BlockPos.of(entry.getLong("Negative")),
				BlockPos.of(entry.getLong("Positive"))));
			charge.capacity = entry.getDouble("Capacity");
			charge.energy = entry.getDouble("Energy");
		}
		return charges;
	}
}
