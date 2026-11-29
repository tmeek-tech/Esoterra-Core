package com.mcremix.fluids;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import com.mcremix.McRemix;

import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.fluids.FluidStack;

/**
 * Water a liquid has been poured into takes on the liquid's colour (0.50.0, Taran): a pipe's stream landing in water
 * ({@link PipeStreams}) mixes in where it lands, and the colour clouds out from there through the water joined to it,
 * every block sharing with its neighbours each half second, so a closed pond ends up evenly coloured and keeps it, while
 * in a lake or the sea it thins until it is gone. A bucket's worth colours the block it is in fully, 27 blocks by half;
 * two liquids poured into the same water mix their colours. Plain water poured in thins it.
 * <p>
 * Kept for each dimension with the world, and sent to the players who can see each chunk, who draw the water in it
 * coloured ({@code client.TintedWater}). The colours themselves are worked out on the client, from each liquid's
 * texture, so only which liquids, and how much of each, is kept here.
 */
public final class WaterTints extends SavedData {
	static final String NAME = McRemix.ID + "_water_tints";
	/** The share of the difference that passes to each watery neighbour, every step: under a sixth, or it rings. */
	static final float SPREAD = .12f;
	/** Less than this much of a liquid in a block (in buckets), and it is too thin to count: gone. */
	public static final float TRACE = .001f;
	/** How strongly a bucket's worth colours the block it is in, as {@code 1 - e^(-DEPTH x)}: 27 blocks show half. */
	public static final float DEPTH = 18.7f;
	/** Ticks between steps of spreading, between telling players of changes, and between looking everything over. */
	static final int STEP = 10, SEND = 20, SWEEP = 600;
	/** The most blocks of coloured water a dimension keeps: past this, colour spreading into more water is lost. */
	static final int MOST = 16384;
	/** The most liquids one block of water holds the colour of at once. */
	static final int KINDS = 2;
	private static final Direction[] AROUND = Direction.values();

	/** Every liquid that has been poured into water in this dimension, by the index the blocks keep. */
	private final List<FluidStack> liquids = new ArrayList<>();
	private final Long2ObjectOpenHashMap<Cell> cells = new Long2ObjectOpenHashMap<>();
	private final Long2ObjectOpenHashMap<LongOpenHashSet> byChunk = new Long2ObjectOpenHashMap<>();
	private LongOpenHashSet active = new LongOpenHashSet();
	private final LongOpenHashSet changedChunks = new LongOpenHashSet();

	/** One block of coloured water: up to {@link #KINDS} liquids, and how much of each, in buckets. */
	static final class Cell {
		final int[] kind = { -1, -1 };
		final float[] amount = new float[KINDS];
		/** What the players were last told, to tell them only of changes they would see. */
		int shown;

		float total() {
			return amount[0] + amount[1];
		}

		boolean empty() {
			return kind[0] < 0 && kind[1] < 0;
		}

		float of(int k) {
			for (int i = 0; i < KINDS; i++)
				if (kind[i] == k)
					return amount[i];
			return 0;
		}

		boolean holds(int k) {
			return kind[0] == k || kind[1] == k;
		}

		/** Changes how much of liquid {@code k} it holds by {@code x}, taking it in if it is new and more than nothing. */
		void change(int k, float x) {
			for (int i = 0; i < KINDS; i++)
				if (kind[i] == k) {
					amount[i] = Math.max(0, amount[i] + x);
					return;
				}
			if (x > 0)
				add(k, x);
		}

		/** Adds {@code x} of liquid {@code k}, in place of the weaker one if it already holds two others. */
		void add(int k, float x) {
			for (int i = 0; i < KINDS; i++)
				if (kind[i] == k) {
					amount[i] += x;
					return;
				}
			for (int i = 0; i < KINDS; i++)
				if (kind[i] < 0) {
					kind[i] = k;
					amount[i] = x;
					return;
				}
			int weaker = amount[0] <= amount[1] ? 0 : 1;
			if (amount[weaker] < x) {
				kind[weaker] = k;
				amount[weaker] = x;
			}
		}

		/** Drops what is too thin to count. */
		void trim() {
			for (int i = 0; i < KINDS; i++)
				if (kind[i] >= 0 && amount[i] < TRACE) {
					kind[i] = -1;
					amount[i] = 0;
				}
		}

		/**
		 * What a player sees of it, packed: the first liquid's index, the second's (255 for none), the second's share of
		 * the colour, and how strong the colour is, a byte each. Strength and share are rounded to what an eye tells.
		 */
		int shown() {
			float total = total();
			if (total <= 0)
				return 0;
			int strength = Math.round((1 - (float) Math.exp(-DEPTH * total)) * 255);
			int share = Math.round(amount[1] / total * 255);
			int a = kind[0] < 0 ? kind[1] : kind[0], b = kind[0] < 0 || kind[1] < 0 ? 255 : kind[1];
			if (b == 255)
				share = 0;
			// to a 64th of strength and a 32nd of share: finer is never seen, and would only make work
			return (a & 255) << 24 | (b & 255) << 16 | (share & 0xF8) << 8 | strength & 0xFC;
		}
	}

	public static WaterTints get(ServerLevel level) {
		return level.getDataStorage().computeIfAbsent(WaterTints::load, WaterTints::new, NAME);
	}

	/** Pours {@code buckets} of {@code liquid} into the water at {@code pos}. */
	public static void deposit(ServerLevel level, BlockPos pos, FluidStack liquid, float buckets) {
		if (buckets <= 0 || liquid.isEmpty() || !level.getFluidState(pos).is(FluidTags.WATER))
			return;
		get(level).add(pos.asLong(), liquid, buckets);
	}

	void add(long pos, FluidStack liquid, float buckets) {
		int k = kindOf(liquid);
		if (k < 0)
			return;
		Cell cell = cells.get(pos);
		if (cell == null) {
			if (cells.size() >= MOST)
				return;
			cell = new Cell();
			put(pos, cell);
		}
		cell.add(k, buckets);
		active.add(pos);
		setDirty();
	}

	/** How much of any liquid is in the water at {@code pos}, in buckets. */
	public float amountAt(BlockPos pos) {
		Cell cell = cells.get(pos.asLong());
		return cell == null ? 0 : cell.total();
	}

	/** How much of {@code liquid} is in the water at {@code pos}, in buckets. */
	public float amountAt(BlockPos pos, FluidStack liquid) {
		Cell cell = cells.get(pos.asLong());
		int k = indexOf(liquid);
		return cell == null || k < 0 ? 0 : cell.of(k);
	}

	/** How much colour is in the dimension's water in all, in buckets. */
	public float total() {
		float total = 0;
		for (Cell cell : cells.values())
			total += cell.total();
		return total;
	}

	public int blocks() {
		return cells.size();
	}

	/** The liquids poured into water here, by index: what a client is told along with the blocks. */
	public List<FluidStack> liquids() {
		return liquids;
	}

	private int indexOf(FluidStack liquid) {
		for (int i = 0; i < liquids.size(); i++)
			if (liquids.get(i).isFluidEqual(liquid))
				return i;
		return -1;
	}

	private int kindOf(FluidStack liquid) {
		int k = indexOf(liquid);
		if (k >= 0)
			return k;
		if (liquids.size() >= 255)
			return -1;
		FluidStack kept = liquid.copy();
		kept.setAmount(1);
		liquids.add(kept);
		return liquids.size() - 1;
	}

	private void put(long pos, Cell cell) {
		cells.put(pos, cell);
		long chunk = ChunkPos.asLong(BlockPos.getX(pos) >> 4, BlockPos.getZ(pos) >> 4);
		byChunk.computeIfAbsent(chunk, c -> new LongOpenHashSet()).add(pos);
	}

	private void remove(long pos) {
		Cell cell = cells.remove(pos);
		if (cell == null)
			return;
		long chunk = ChunkPos.asLong(BlockPos.getX(pos) >> 4, BlockPos.getZ(pos) >> 4);
		LongOpenHashSet in = byChunk.get(chunk);
		if (in != null) {
			in.remove(pos);
			if (in.isEmpty())
				byChunk.remove(chunk);
		}
		if (cell.shown != 0)
			changedChunks.add(chunk);
	}

	/** The server, every tick, for each dimension that has any. */
	public static void tick(ServerLevel level) {
		WaterTints tints = level.getDataStorage().get(WaterTints::load, NAME);
		if (tints == null || tints.cells.isEmpty() && tints.changedChunks.isEmpty())
			return;
		long now = level.getGameTime();
		if (now % SWEEP == 0)
			tints.active.addAll(tints.cells.keySet());
		if (now % STEP == 0)
			tints.step(level);
		if (now % SEND == 0)
			tints.send(level);
	}

	/**
	 * One step of spreading: each block of coloured water still changing shares with each watery neighbour a part of
	 * the difference between them, of each liquid. Every pair is worked out once, from how things stood at the start,
	 * so what one gives the other gets and none is made or lost. A block that is no longer water loses its colour; one
	 * that settles stops being worked on until something near changes, or the next look over everything.
	 */
	public void step(ServerLevel level) {
		if (active.isEmpty())
			return;
		Long2ObjectOpenHashMap<Delta> moved = new Long2ObjectOpenHashMap<>();
		LongOpenHashSet next = new LongOpenHashSet();
		BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos(), near = new BlockPos.MutableBlockPos();
		// first what is no longer water loses its colour, so none is shared with it
		for (LongIterator it = active.iterator(); it.hasNext();) {
			long pos = it.nextLong();
			at.set(pos);
			if (!cells.containsKey(pos) || level.isLoaded(at) && !level.getFluidState(at).is(FluidTags.WATER)) {
				remove(pos);
				it.remove();
			}
		}
		for (LongIterator it = active.iterator(); it.hasNext();) {
			long pos = it.nextLong();
			Cell cell = cells.get(pos);
			at.set(pos);
			if (!level.isLoaded(at)) {
				// waits for its chunk
				next.add(pos);
				continue;
			}
			for (Direction d : AROUND) {
				near.setWithOffset(at, d);
				long n = near.asLong();
				Cell other = cells.get(n);
				// a pair is done from the side that is still changing, and from the lower if both are
				if (other != null && n < pos && active.contains(n))
					continue;
				// coloured water is known to be water; plain water next to it is looked at
				if (other == null && (!level.isLoaded(near) || !level.getFluidState(near).is(FluidTags.WATER)))
					continue;
				for (int i = 0; i < KINDS * 2; i++) {
					Cell from = i < KINDS ? cell : other;
					if (from == null)
						continue;
					int k = from.kind[i % KINDS];
					// each liquid once: the other's, only those this one hasn't
					if (k < 0 || i >= KINDS && cell.holds(k))
						continue;
					float here = cell.of(k), there = other == null ? 0 : other.of(k);
					float flow = SPREAD * (here - there);
					if (flow == 0)
						continue;
					moved.computeIfAbsent(pos, p -> new Delta()).add(k, -flow);
					moved.computeIfAbsent(n, p -> new Delta()).add(k, flow);
				}
			}
		}
		for (Long2ObjectMap.Entry<Delta> e : moved.long2ObjectEntrySet()) {
			long pos = e.getLongKey();
			Delta delta = e.getValue();
			Cell cell = cells.get(pos);
			if (cell == null) {
				if (cells.size() >= MOST)
					continue;
				cell = new Cell();
				put(pos, cell);
			}
			for (int i = 0; i < delta.count; i++)
				cell.change(delta.kinds[i], delta.amounts[i]);
			cell.trim();
			if (cell.empty()) {
				remove(pos);
				continue;
			}
			if (delta.stirred > TRACE / 10)
				next.add(pos);
			int shown = cell.shown();
			if (shown != cell.shown) {
				cell.shown = shown;
				changedChunks.add(ChunkPos.asLong(BlockPos.getX(pos) >> 4, BlockPos.getZ(pos) >> 4));
			}
		}
		active = next;
		setDirty();
	}

	/** What one step moves into or out of one block: a little list, as a block meets only a few liquids. */
	private static final class Delta {
		int[] kinds = new int[4];
		float[] amounts = new float[4];
		int count;
		float stirred;

		void add(int k, float x) {
			stirred += Math.abs(x);
			for (int i = 0; i < count; i++)
				if (kinds[i] == k) {
					amounts[i] += x;
					return;
				}
			if (count == kinds.length) {
				kinds = java.util.Arrays.copyOf(kinds, count * 2);
				amounts = java.util.Arrays.copyOf(amounts, count * 2);
			}
			kinds[count] = k;
			amounts[count++] = x;
		}
	}

	/** Tells the players who can see each chunk whose colours they would see have changed. */
	void send(ServerLevel level) {
		for (LongIterator it = changedChunks.iterator(); it.hasNext();) {
			long chunk = it.nextLong();
			int x = ChunkPos.getX(chunk), z = ChunkPos.getZ(chunk);
			if (!level.hasChunk(x, z))
				continue;
			TintNetwork.sendChunk(level, level.getChunk(x, z), chunk(x, z, level.getMinBuildHeight()));
		}
		changedChunks.clear();
	}

	/** What the players near chunk {@code x, z} are told of its coloured water. */
	public TintNetwork.ChunkTints chunk(int x, int z, int minY) {
		LongSet in = byChunk.get(ChunkPos.asLong(x, z));
		List<FluidStack> used = new ArrayList<>();
		int[] where = new int[in == null ? 0 : in.size()], what = new int[where.length];
		int n = 0;
		if (in != null)
			for (LongIterator it = in.iterator(); it.hasNext();) {
				long pos = it.nextLong();
				Cell cell = cells.get(pos);
				int shown = cell == null ? 0 : cell.shown();
				if (cell != null)
					cell.shown = shown;
				if ((shown & 0xFF) == 0)
					continue;
				int a = local(used, shown >>> 24), b = shown >>> 16 & 255;
				b = b == 255 ? 255 : local(used, b);
				where[n] = BlockPos.getX(pos) & 15 | (BlockPos.getZ(pos) & 15) << 4 | BlockPos.getY(pos) - minY << 8;
				what[n] = a << 24 | b << 16 | shown & 0xFFFF;
				n++;
			}
		return new TintNetwork.ChunkTints(x, z, used, java.util.Arrays.copyOf(where, n), java.util.Arrays.copyOf(what, n));
	}

	/** The index of liquid {@code k} among those a chunk's message names, adding it if it isn't yet. */
	private int local(List<FluidStack> used, int k) {
		FluidStack liquid = liquids.get(k);
		for (int i = 0; i < used.size(); i++)
			if (used.get(i).isFluidEqual(liquid))
				return i;
		used.add(liquid);
		return used.size() - 1;
	}

	/** Whether chunk {@code x, z} has any coloured water, for a player who starts to see it. */
	public boolean has(int x, int z) {
		return byChunk.containsKey(ChunkPos.asLong(x, z));
	}

	@Nullable
	public static WaterTints existing(ServerLevel level) {
		return level.getDataStorage().get(WaterTints::load, NAME);
	}

	@Override
	public CompoundTag save(CompoundTag tag) {
		ListTag kinds = new ListTag();
		for (FluidStack liquid : liquids)
			kinds.add(liquid.writeToNBT(new CompoundTag()));
		tag.put("Liquids", kinds);
		long[] where = new long[cells.size()];
		int[] which = new int[where.length], first = new int[where.length], second = new int[where.length];
		int i = 0;
		for (Long2ObjectMap.Entry<Cell> e : cells.long2ObjectEntrySet()) {
			Cell cell = e.getValue();
			where[i] = e.getLongKey();
			which[i] = (cell.kind[0] & 255) | (cell.kind[1] & 255) << 8;
			first[i] = Float.floatToIntBits(cell.amount[0]);
			second[i] = Float.floatToIntBits(cell.amount[1]);
			i++;
		}
		tag.putLongArray("Blocks", where);
		tag.putIntArray("Kinds", which);
		tag.putIntArray("First", first);
		tag.putIntArray("Second", second);
		return tag;
	}

	public static WaterTints load(CompoundTag tag) {
		WaterTints tints = new WaterTints();
		for (Tag t : tag.getList("Liquids", Tag.TAG_COMPOUND))
			tints.liquids.add(FluidStack.loadFluidStackFromNBT((CompoundTag) t));
		long[] where = tag.getLongArray("Blocks");
		int[] which = tag.getIntArray("Kinds"), first = tag.getIntArray("First"), second = tag.getIntArray("Second");
		for (int i = 0; i < where.length && i < which.length && i < first.length && i < second.length; i++) {
			Cell cell = new Cell();
			int a = which[i] & 255, b = which[i] >> 8 & 255;
			cell.kind[0] = a == 255 || a >= tints.liquids.size() ? -1 : a;
			cell.kind[1] = b == 255 || b >= tints.liquids.size() ? -1 : b;
			cell.amount[0] = cell.kind[0] < 0 ? 0 : Float.intBitsToFloat(first[i]);
			cell.amount[1] = cell.kind[1] < 0 ? 0 : Float.intBitsToFloat(second[i]);
			if (cell.empty())
				continue;
			cell.shown = cell.shown();
			tints.put(where[i], cell);
			tints.active.add(where[i]);
		}
		return tints;
	}
}
