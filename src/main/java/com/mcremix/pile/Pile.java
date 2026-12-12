package com.mcremix.pile;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;

import com.mcremix.registry.ModPile;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A graphite pile as one of its channels traces it (0.132.0): every block of graphite and every fuel channel joined to
 * it face to face, the box round them, and what the physics needs of its shape ({@link PileModel}). The channel lowest
 * in the world (then furthest north, then west) leads it ({@link FuelChannelBlockEntity}).
 */
public final class Pile {
	/** The most blocks one trace follows: a pile twenty blocks a side. */
	public static final int MOST = 8000;
	/** The biggest box a pile may fill: blocks strung out further than this make no pile that works. */
	public static final int MOST_BOX = 32 * 32 * 32;

	public final List<BlockPos> channels;
	public final LongOpenHashSet blocks;
	public final int graphite;
	public final int minX, minY, minZ, maxX, maxY, maxZ;
	/** Places in its box that are neither graphite nor channel: shafts, gaps, what is set into it. */
	public final List<BlockPos> holes;
	/** Its blocks with none of it above: where boilers sit. */
	public final List<BlockPos> top;
	/** Faces of its blocks open to anything not its own. */
	public final int openFaces;
	/** For each channel, how much graphite lies on the four sides of its bore, 0 to 1. */
	public final double[] moderation;
	/** For each channel, the flux's shape where it lies, 1 in the middle of the box. */
	public final double[] flux;
	/** The squared flux summed over every place in the box, which a rod's share of it is measured against. */
	public final double fluxSquares;
	/** What stays in of the neutrons, for the box's size. */
	public final double nonLeakage;
	/** What it keeps for the holes in its box. */
	public final double filled;
	/** Whether every block round it was loaded when it was traced: a trace stops at unloaded chunks. */
	public final boolean loaded;
	/**
	 * Whether it is too big to work as a pile: more than {@link #MOST} blocks, or strung out over a box bigger than
	 * {@link #MOST_BOX}. Such a pile has no holes counted and multiplies nothing.
	 */
	public final boolean tooBig;

	private Pile(List<BlockPos> channels, LongOpenHashSet blocks, int graphite, int[] box, List<BlockPos> holes,
		List<BlockPos> top, int openFaces, double[] moderation, double[] flux, boolean loaded, boolean tooBig) {
		this.channels = channels;
		this.blocks = blocks;
		this.graphite = graphite;
		minX = box[0];
		minY = box[1];
		minZ = box[2];
		maxX = box[3];
		maxY = box[4];
		maxZ = box[5];
		this.holes = holes;
		this.top = top;
		this.openFaces = openFaces;
		this.moderation = moderation;
		this.flux = flux;
		this.loaded = loaded;
		this.tooBig = tooBig;
		fluxSquares = PileModel.squares(sizeX()) * PileModel.squares(sizeY()) * PileModel.squares(sizeZ());
		nonLeakage = PileModel.nonLeakage(sizeX(), sizeY(), sizeZ());
		filled = 1 - PileModel.HOLE_LOSS * holes.size() / (double) volume();
	}

	public int sizeX() {
		return maxX - minX + 1;
	}

	public int sizeY() {
		return maxY - minY + 1;
	}

	public int sizeZ() {
		return maxZ - minZ + 1;
	}

	public int volume() {
		return sizeX() * sizeY() * sizeZ();
	}

	public boolean contains(BlockPos pos) {
		return blocks.contains(pos.asLong());
	}

	public boolean inBox(BlockPos pos) {
		return pos.getX() >= minX && pos.getX() <= maxX && pos.getY() >= minY && pos.getY() <= maxY
			&& pos.getZ() >= minZ && pos.getZ() <= maxZ;
	}

	/** The flux's shape at {@code pos}, 1 in the middle of the box and 0 outside it. */
	public double fluxAt(BlockPos pos) {
		if (!inBox(pos))
			return 0;
		return PileModel.cosine(pos.getX() - minX, sizeX()) * PileModel.cosine(pos.getY() - minY, sizeY())
			* PileModel.cosine(pos.getZ() - minZ, sizeZ());
	}

	/** The channel that leads it: the lowest, then furthest north, then west. */
	public BlockPos leader() {
		BlockPos best = null;
		for (BlockPos pos : channels)
			if (best == null || pos.compareTo(best) < 0)
				best = pos;
		return best;
	}

	public static boolean part(BlockState state) {
		return state.is(ModPile.GRAPHITE_BLOCK.get()) || state.getBlock() instanceof FuelChannelBlock;
	}

	/** Traces the pile out from the channel at {@code start}. */
	public static Pile trace(Level level, BlockPos start) {
		LongOpenHashSet seen = new LongOpenHashSet();
		ArrayDeque<BlockPos> open = new ArrayDeque<>();
		List<BlockPos> channels = new ArrayList<>();
		List<BlockPos> top = new ArrayList<>();
		int graphite = 0, faces = 0;
		boolean loaded = true, tooBig = false;
		int[] box = { start.getX(), start.getY(), start.getZ(), start.getX(), start.getY(), start.getZ() };
		seen.add(start.asLong());
		open.add(start);
		while (!open.isEmpty()) {
			BlockPos pos = open.poll();
			BlockState state = level.getBlockState(pos);
			if (state.getBlock() instanceof FuelChannelBlock)
				channels.add(pos);
			else
				graphite++;
			box[0] = Math.min(box[0], pos.getX());
			box[1] = Math.min(box[1], pos.getY());
			box[2] = Math.min(box[2], pos.getZ());
			box[3] = Math.max(box[3], pos.getX());
			box[4] = Math.max(box[4], pos.getY());
			box[5] = Math.max(box[5], pos.getZ());
			for (Direction side : Direction.values()) {
				BlockPos next = pos.relative(side);
				if (!level.isLoaded(next)) {
					loaded = false;
					faces++;
					continue;
				}
				if (!part(level.getBlockState(next))) {
					faces++;
					if (side == Direction.UP)
						top.add(pos);
					continue;
				}
				if (seen.contains(next.asLong()))
					continue;
				if (seen.size() >= MOST) {
					tooBig = true;
					continue;
				}
				seen.add(next.asLong());
				open.add(next);
			}
		}
		long volume = (long) (box[3] - box[0] + 1) * (box[4] - box[1] + 1) * (box[5] - box[2] + 1);
		tooBig |= volume > MOST_BOX;
		// the holes in its box: whatever isn't graphite or a channel, where a rod or solution may go
		List<BlockPos> holes = new ArrayList<>();
		BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
		if (!tooBig)
			for (int x = box[0]; x <= box[3]; x++)
				for (int y = box[1]; y <= box[4]; y++)
					for (int z = box[2]; z <= box[5]; z++)
						if (!seen.contains(at.set(x, y, z).asLong()))
							holes.add(at.immutable());
		double[] moderation = new double[channels.size()];
		double[] flux = new double[channels.size()];
		Pile pile = new Pile(channels, seen, graphite, box, holes, top, faces, moderation, flux, loaded, tooBig);
		for (int i = 0; i < channels.size(); i++) {
			BlockPos pos = channels.get(i);
			Direction.Axis axis = level.getBlockState(pos).getValue(FuelChannelBlock.AXIS);
			int around = 0;
			for (Direction side : Direction.values())
				if (side.getAxis() != axis && level.isLoaded(pos.relative(side))
					&& level.getBlockState(pos.relative(side)).is(ModPile.GRAPHITE_BLOCK.get()))
					around++;
			moderation[i] = around / 4.0;
			flux[i] = pile.fluxAt(pos);
		}
		return pile;
	}
}
