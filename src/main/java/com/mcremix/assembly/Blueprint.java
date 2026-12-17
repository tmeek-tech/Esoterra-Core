package com.mcremix.assembly;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

import javax.annotation.Nullable;

import com.mcremix.kinetics.PlateSteel;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.shapes.CollisionContext;

/**
 * What a multiblock is built from, block by block (0.63.0, Taran: "Can you make it so multiblocks are placed one block
 * at a time and assemble into the multiblock when they're complete?"). Since 0.70.0 (Taran: "make them form when you
 * place the right blocks down, rather than being blocks of their own") it is built of ordinary blocks only: bricks,
 * casings, pipes, girders, a crucible or a transformer core, in the right pattern, and the cells left open kept clear.
 * When the last block goes in, in any order, the whole turns into the formed multiblock ({@link Assembly}). Taking any
 * block of a formed one away turns the rest back into what they were built from, and the block taken drops what was
 * put there.
 * <p>
 * A blueprint is drawn as its multiblock's parts are numbered, facing north, a layer at a time from the bottom: each
 * layer rows from north to south, each row cells from west to east. {@code .} is a cell left open, and any other
 * letter a block from the legend.
 */
public final class Blueprint {
	/** Where a part is from its multiblock's lowest north-west corner, faced a way. */
	@FunctionalInterface
	public interface Geometry {
		BlockPos offset(int part, Direction facing);
	}

	/** The formed multiblock's blocks: the state of each part, and which part a formed block is. */
	public interface Formed {
		/** A part's formed state, faced {@code facing}. */
		BlockState state(int part, Direction facing);

		/** Which of this multiblock's parts a block is, or -1 if it is none of them. */
		int part(BlockState state);

		Direction facing(BlockState state);
	}

	/**
	 * A way a multiblock at an origin faces because of what is round it, or null: for one that has to stand on another
	 * (a blast furnace's section on the one under it), the way that one faces, which it takes; for one that would
	 * rather face as something already on it does (a hearth rebuilt under its bosh), the way that faces.
	 */
	@FunctionalInterface
	public interface Footing {
		@Nullable
		Direction facing(BlockGetter level, BlockPos origin);
	}

	/** How a multiblock's blocks stand, faced a way: all there, all there but for someone in the way, or not yet. */
	public enum Fit {
		COMPLETE, OCCUPIED, INCOMPLETE
	}

	private final String name;
	private final int parts, heart, height;
	/** The block in each cell, or none (left open). */
	private final List<Supplier<? extends Block>> cells;
	private final Geometry geometry;
	private final Formed formed;
	@Nullable
	private final Footing footing, preferred;
	private final Supplier<? extends ItemLike> icon;
	/** Which parts each block goes in, worked out the first time it's asked, once the blocks exist. */
	private Map<Block, int[]> byBlock;
	private int[] openParts;

	private Blueprint(Builder builder) {
		this.name = builder.name;
		this.geometry = builder.geometry;
		this.formed = builder.formed;
		this.footing = builder.footing;
		this.preferred = builder.preferred;
		this.icon = builder.icon;
		this.heart = builder.heart;
		List<Supplier<? extends Block>> cells = new ArrayList<>();
		for (String layer : builder.layers)
			for (String row : layer.split("/"))
				for (char c : row.toCharArray()) {
					if (c != '.' && !builder.legend.containsKey(c))
						throw new IllegalArgumentException(name + ": no block for '" + c + "'");
					cells.add(c == '.' ? null : builder.legend.get(c));
				}
		this.cells = cells;
		this.parts = cells.size();
		this.height = builder.layers.size();
		if (heart < 0 || heart >= parts)
			throw new IllegalArgumentException(name + " has no heart");
	}

	public static Builder builder(String name) {
		return new Builder(name);
	}

	public String name() {
		return name;
	}

	public int parts() {
		return parts;
	}

	/** Blocks tall. */
	public int height() {
		return height;
	}

	/** The part that holds what the formed multiblock holds, where it is heard and where its sums are done. */
	public int heart() {
		return heart;
	}

	/** The item it is shown as, in JEI, Ponder and the quests: no recipe makes it and it sets nothing down. */
	public ItemStack icon() {
		return new ItemStack(icon.get());
	}

	/** The block a part is built from, or null for a cell left open. */
	@Nullable
	public Block shell(int part) {
		Supplier<? extends Block> cell = cells.get(part);
		return cell == null ? null : cell.get();
	}

	public boolean open(int part) {
		return cells.get(part) == null;
	}

	public BlockPos offset(int part, Direction facing) {
		return geometry.offset(part, facing);
	}

	/** Where a part is, for a multiblock whose lowest north-west corner is at {@code origin}. */
	public BlockPos at(BlockPos origin, int part, Direction facing) {
		return origin.offset(offset(part, facing));
	}

	/** The lowest north-west corner of a multiblock whose part {@code part} is at {@code pos}. */
	public BlockPos origin(BlockPos pos, int part, Direction facing) {
		return pos.subtract(offset(part, facing));
	}

	/** How many of each block it takes, the most first. */
	public Map<Block, Integer> bill() {
		Map<Block, Integer> bill = new LinkedHashMap<>();
		for (int part = 0; part < parts; part++) {
			Block shell = shell(part);
			if (shell != null)
				bill.merge(shell, 1, Integer::sum);
		}
		List<Map.Entry<Block, Integer>> sorted = new ArrayList<>(bill.entrySet());
		sorted.sort((a, b) -> b.getValue() - a.getValue());
		Map<Block, Integer> out = new LinkedHashMap<>();
		for (Map.Entry<Block, Integer> entry : sorted)
			out.put(entry.getKey(), entry.getValue());
		return out;
	}

	/** How many blocks it takes. */
	public int blocks() {
		return parts - openParts().length;
	}

	/** Whether any of its cells is built from {@code block}. */
	public boolean uses(Block block) {
		return partsOf(block).length > 0;
	}

	/** The parts built from {@code block}. */
	public int[] partsOf(Block block) {
		if (byBlock == null) {
			Map<Block, List<Integer>> lists = new IdentityHashMap<>();
			List<Integer> open = new ArrayList<>();
			for (int part = 0; part < parts; part++) {
				Block shell = shell(part);
				if (shell == null)
					open.add(part);
				else
					lists.computeIfAbsent(shell, b -> new ArrayList<>()).add(part);
			}
			Map<Block, int[]> map = new IdentityHashMap<>();
			lists.forEach((b, list) -> map.put(b, list.stream().mapToInt(Integer::intValue).toArray()));
			openParts = open.stream().mapToInt(Integer::intValue).toArray();
			byBlock = map;
		}
		return byBlock.getOrDefault(standsFor(block), new int[0]);
	}

	/**
	 * The block a placed one counts as in a blueprint: itself, but for plate steel in any form, weathered or waxed,
	 * which counts as Create's plate steel (0.154.0), so a yoke rusted in the rain still forms. A multiblock coming apart
	 * gives back bright plate steel.
	 */
	public static Block standsFor(Block block) {
		return PlateSteel.isBlock(block) ? PlateSteel.bright() : block;
	}

	/** The cells left open. */
	public int[] openParts() {
		if (openParts == null)
			partsOf(Blocks.AIR);
		return openParts;
	}

	/** Whether it forms only standing on something, such as a blast furnace's section on the one under it. */
	public boolean needsFooting() {
		return footing != null;
	}

	/**
	 * For one that stands on another, the way a multiblock at {@code origin} has to face: the way what it stands on
	 * faces, or null if nothing it can stand on is there (or it needs nothing under it).
	 */
	@Nullable
	public Direction footing(BlockGetter level, BlockPos origin) {
		return footing == null ? null : footing.facing(level, origin);
	}

	/**
	 * The way a multiblock at {@code origin} that fits more than one way would rather face, such as the way a section
	 * already standing on it faces; null if it has no such leaning, and its builder decides.
	 */
	@Nullable
	public Direction preferred(BlockGetter level, BlockPos origin) {
		return preferred == null ? null : preferred.facing(level, origin);
	}

	// ------------------------------------------------------------------------------------------------ checking

	/**
	 * Whether every block of a multiblock at {@code origin}, faced {@code facing}, is in and every cell left open is
	 * clear of blocks; and if so, whether anyone stands where it will stand.
	 */
	public Fit fit(Level level, BlockPos origin, Direction facing) {
		boolean occupied = false;
		for (int part = 0; part < parts; part++) {
			BlockPos at = at(origin, part, facing);
			if (!level.isInWorldBounds(at) || !level.isLoaded(at))
				return Fit.INCOMPLETE;
			BlockState there = level.getBlockState(at);
			Block shell = shell(part);
			if (shell != null) {
				if (standsFor(there.getBlock()) != shell)
					return Fit.INCOMPLETE;
			} else if (!there.canBeReplaced())
				return Fit.INCOMPLETE;
			if (!occupied && !level.isUnobstructed(formed.state(part, facing), at, CollisionContext.empty()))
				occupied = true;
		}
		return occupied ? Fit.OCCUPIED : Fit.COMPLETE;
	}

	/** A part still to build: where it is and what goes there (none, for an open cell); {@code blocked} if something
	 * else stands there. */
	public record Need(int part, BlockPos pos, @Nullable Block block, boolean blocked) {}

	/** How far a multiblock at an origin, faced a way, is built: what it still needs, and how many blocks are in. */
	public record Plan(Blueprint blueprint, BlockPos origin, Direction facing, List<Need> needs, int built) {
		public boolean complete() {
			return needs.isEmpty();
		}

		/** The blocks still to put in, how many of each, the most first. */
		public Map<Block, Integer> missing() {
			Map<Block, Integer> missing = new LinkedHashMap<>();
			for (Need need : needs)
				if (need.block() != null)
					missing.merge(need.block(), 1, Integer::sum);
			return missing;
		}

		public int blocked() {
			int blocked = 0;
			for (Need need : needs)
				if (need.blocked())
					blocked++;
			return blocked;
		}
	}

	/** What a multiblock at {@code origin}, faced {@code facing}, still needs. */
	public Plan plan(BlockGetter level, BlockPos origin, Direction facing) {
		List<Need> needs = new ArrayList<>();
		int built = 0;
		for (int part = 0; part < parts; part++) {
			BlockPos at = at(origin, part, facing);
			BlockState there = level.getBlockState(at);
			Block shell = shell(part);
			if (shell == null) {
				if (!there.canBeReplaced())
					needs.add(new Need(part, at, null, true));
			} else if (standsFor(there.getBlock()) == shell)
				built++;
			else
				needs.add(new Need(part, at, shell, !there.canBeReplaced()));
		}
		return new Plan(this, origin, facing, needs, built);
	}

	// ------------------------------------------------------------------------------------------------ forming

	/** Turns every block of a complete multiblock at {@code origin} into its formed part, faced {@code facing}. */
	public void form(Level level, BlockPos origin, Direction facing) {
		for (int part = 0; part < parts; part++)
			level.setBlock(at(origin, part, facing), formed.state(part, facing), Block.UPDATE_ALL);
		BlockPos heart = at(origin, this.heart, facing);
		level.playSound(null, heart, SoundEvents.SMITHING_TABLE_USE, SoundSource.BLOCKS, 0.9f, 0.8f);
		level.playSound(null, heart, SoundEvents.ANVIL_PLACE, SoundSource.BLOCKS, 0.35f, 1.4f);
		Assembly.formed(level, this, origin, facing);
	}

	/** Sets the whole multiblock down formed, no questions asked, as a structure or a test would; returns its heart. */
	public BlockPos build(Level level, BlockPos origin, Direction facing) {
		for (int part = 0; part < parts; part++)
			level.setBlock(at(origin, part, facing), formed.state(part, facing), Block.UPDATE_ALL);
		return at(origin, heart, facing);
	}

	/** Sets down its blocks, unformed, as a player would build it: every block but {@code skip}; returns its heart. */
	public BlockPos lay(Level level, BlockPos origin, Direction facing, int... skip) {
		outer:
		for (int part = 0; part < parts; part++) {
			for (int s : skip)
				if (s == part)
					continue outer;
			level.setBlock(at(origin, part, facing), unformedState(part), Block.UPDATE_ALL);
		}
		return at(origin, heart, facing);
	}

	/** The formed state of a part faced {@code facing}. */
	public BlockState formedState(int part, Direction facing) {
		return formed.state(part, facing);
	}

	/** The state a part goes back to when its multiblock comes apart: the block built there, or air. */
	public BlockState unformedState(int part) {
		Block shell = shell(part);
		return shell == null ? Blocks.AIR.defaultBlockState() : shell.defaultBlockState();
	}

	/** Which of its parts a formed block is, or -1. */
	public int part(BlockState state) {
		return formed.part(state);
	}

	public Direction facing(BlockState state) {
		return formed.facing(state);
	}

	// ------------------------------------------------------------------------------------------------ coming apart

	/**
	 * A formed block of it at {@code pos} is going: every other block of its multiblock turns back into what it was
	 * built from. Not while moving (a contraption lifts its blocks one at a time), and not for a block only changing
	 * its state.
	 */
	public void removed(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
		if (moving || level.isClientSide || newState.is(state.getBlock()) || Assembly.busy())
			return;
		int part = formed.part(state);
		if (part < 0)
			return;
		Direction facing = formed.facing(state);
		BlockPos origin = origin(pos, part, facing);
		List<BlockPos> shells = new ArrayList<>();
		Assembly.busy(true);
		try {
			for (int other = 0; other < parts; other++) {
				if (other == part)
					continue;
				BlockPos at = at(origin, other, facing);
				BlockState there = level.getBlockState(at);
				if (formed.part(there) != other || formed.facing(there) != facing)
					continue;
				level.setBlock(at, unformedState(other), Block.UPDATE_ALL);
				if (shell(other) != null)
					shells.add(at);
			}
			// pipes, girders, bars and the like join up again with what they stand beside
			for (BlockPos at : shells) {
				BlockState there = level.getBlockState(at);
				BlockState shaped = Block.updateFromNeighbourShapes(there, level, at);
				if (shaped != there)
					level.setBlock(at, shaped, Block.UPDATE_ALL);
			}
		} finally {
			Assembly.busy(false);
		}
	}

	/** What a formed block drops: the block put in its cell (nothing for a cell left open), as an explosion lets it. */
	public List<ItemStack> drops(BlockState state, LootParams.Builder params) {
		int part = formed.part(state);
		ItemStack stack = part < 0 ? ItemStack.EMPTY : component(part);
		if (stack.isEmpty())
			return List.of();
		Float radius = params.getOptionalParameter(LootContextParams.EXPLOSION_RADIUS);
		if (radius != null && radius > 0 && params.getLevel().random.nextFloat() > 1 / radius)
			return List.of();
		return List.of(stack);
	}

	/** What was put in a formed part's cell: its block, or nothing for a cell left open. */
	public ItemStack component(int part) {
		Block shell = shell(part);
		return shell == null ? ItemStack.EMPTY : new ItemStack(shell);
	}

	/** What picking a formed block gives: the block built there, or for a cell left open the one it takes most of. */
	public ItemStack pick(BlockState state) {
		int part = formed.part(state);
		ItemStack stack = part < 0 ? ItemStack.EMPTY : component(part);
		return stack.isEmpty() ? new ItemStack(bill().keySet().iterator().next()) : stack;
	}

	// ------------------------------------------------------------------------------------------------ building

	public static final class Builder {
		private final String name;
		private final List<String> layers = new ArrayList<>();
		private final Map<Character, Supplier<? extends Block>> legend = new LinkedHashMap<>();
		private Geometry geometry;
		private Formed formed;
		private Footing footing, preferred;
		private Supplier<? extends ItemLike> icon;
		private int heart = -1;

		private Builder(String name) {
			this.name = name;
		}

		/** A layer, bottom first: rows north to south split by {@code /}, cells west to east. */
		public Builder layer(String rows) {
			layers.add(rows);
			return this;
		}

		public Builder where(char letter, Supplier<? extends Block> block) {
			legend.put(letter, block);
			return this;
		}

		public Builder geometry(Geometry geometry) {
			this.geometry = geometry;
			return this;
		}

		public Builder formed(Formed formed) {
			this.formed = formed;
			return this;
		}

		/** The part that holds what it holds. */
		public Builder heart(int part) {
			this.heart = part;
			return this;
		}

		/** It forms only standing on what {@code footing} finds, facing the way that does. */
		public Builder footing(Footing footing) {
			this.footing = footing;
			return this;
		}

		/** Fitting more than one way, it faces the way {@code preferred} finds, if any, before its builder's. */
		public Builder prefers(Footing preferred) {
			this.preferred = preferred;
			return this;
		}

		public Builder icon(Supplier<? extends ItemLike> icon) {
			this.icon = icon;
			return this;
		}

		public Blueprint build() {
			return new Blueprint(this);
		}
	}
}
