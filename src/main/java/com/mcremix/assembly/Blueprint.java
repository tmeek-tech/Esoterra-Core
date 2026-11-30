package com.mcremix.assembly;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.shapes.CollisionContext;

/**
 * What a multiblock is built from, block by block (0.63.0, Taran: "Can you make it so multiblocks are placed one block
 * at a time and assemble into the multiblock when they're complete?"; built on the cards' picks, "its item at the core,
 * shell round it" and "yes, every section"). Its item sets down a core of its own ({@link SectionCoreBlock}), ordinary
 * blocks make the shell round it, and the cells left open stay clear; when the last block is in, in any order, the
 * whole turns into the formed multiblock. Taking any block of a formed one away turns the rest back into what they were
 * built from, and the block taken drops what was put there.
 * <p>
 * A blueprint is drawn as its multiblock's parts are numbered, facing north, a layer at a time from the bottom: each
 * layer rows from north to south, each row cells from west to east. {@code @} is the core, {@code .} a cell left open,
 * and any other letter a shell block from the legend.
 */
public final class Blueprint {
	/** Where a part is from its multiblock's lowest north-west corner, faced a way. */
	@FunctionalInterface
	public interface Geometry {
		BlockPos offset(int part, Direction facing);
	}

	/** The formed multiblock's blocks: the state of each part, and which part a formed block is. */
	public interface Formed {
		/** A part's formed state, faced {@code facing}, built round the core {@code core} (as it was set down). */
		BlockState state(int part, Direction facing, BlockState core);

		/** Which of this multiblock's parts a block is, or -1 if it is none of them. */
		int part(BlockState state);

		Direction facing(BlockState state);
	}

	/** The block in each cell: the core, a shell block, or none (left open). */
	private final String name;
	private final int parts, core;
	private final List<Supplier<? extends Block>> cells;
	private final Geometry geometry;
	private final Formed formed;
	private final Supplier<? extends SectionCoreBlock> coreBlock;
	/** Whether its core is off its middle, so the built shell decides which way it faces: try them all. */
	private final boolean anyFacing;
	@Nullable
	private final Preferred preferred;
	@Nullable
	private final Snap snap;

	/** A facing the multiblock would rather take than its core's, such as the section's under it. */
	@FunctionalInterface
	public interface Preferred {
		@Nullable
		Direction facing(BlockGetter level, BlockPos core);
	}

	/** Where a core set down at {@code at} goes instead, such as square on the section under it; {@code at} if not. */
	@FunctionalInterface
	public interface Snap {
		BlockPos core(BlockGetter level, BlockPos at);
	}

	private Blueprint(Builder builder) {
		this.name = builder.name;
		this.geometry = builder.geometry;
		this.formed = builder.formed;
		this.coreBlock = builder.coreBlock;
		this.anyFacing = builder.anyFacing;
		this.preferred = builder.preferred;
		this.snap = builder.snap;
		List<Supplier<? extends Block>> cells = new ArrayList<>();
		int core = -1;
		for (String layer : builder.layers)
			for (String row : layer.split("/"))
				for (char c : row.toCharArray()) {
					if (c == '@')
						core = cells.size();
					cells.add(c == '.' || c == '@' ? null : builder.legend.get(c));
					if (c != '.' && c != '@' && !builder.legend.containsKey(c))
						throw new IllegalArgumentException(name + ": no block for '" + c + "'");
				}
		if (core < 0)
			throw new IllegalArgumentException(name + " has no core");
		this.cells = cells;
		this.parts = cells.size();
		this.core = core;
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

	/** The core's part: the cell its item goes in. */
	public int core() {
		return core;
	}

	public SectionCoreBlock coreBlock() {
		return coreBlock.get();
	}

	/** The shell block a part is built from, or null for the core and for cells left open. */
	@Nullable
	public Block shell(int part) {
		Supplier<? extends Block> cell = cells.get(part);
		return cell == null ? null : cell.get();
	}

	public boolean open(int part) {
		return part != core && cells.get(part) == null;
	}

	public BlockPos offset(int part, Direction facing) {
		return geometry.offset(part, facing);
	}

	/** The lowest north-west corner of a multiblock whose core is at {@code core}, faced {@code facing}. */
	public BlockPos origin(BlockPos core, Direction facing) {
		return core.subtract(offset(this.core, facing));
	}

	/** Where a part is, for a multiblock whose core is at {@code core}. */
	public BlockPos at(BlockPos core, int part, Direction facing) {
		return origin(core, facing).offset(offset(part, facing));
	}

	/** How many of each shell block it takes, the most first. */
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

	/** Whether any of its cells is built from {@code block}. */
	public boolean uses(Block block) {
		for (int part = 0; part < parts; part++)
			if (shell(part) == block)
				return true;
		return false;
	}

	// ------------------------------------------------------------------------------------------------ facing

	/** The ways it could face, round a core at {@code pos}: the preferred way, the core's own, then (if any) the rest. */
	public List<Direction> facings(BlockGetter level, BlockPos pos, BlockState coreState) {
		Set<Direction> facings = new LinkedHashSet<>();
		Direction preferred = this.preferred == null ? null : this.preferred.facing(level, pos);
		if (preferred != null)
			facings.add(preferred);
		facings.add(SectionCoreBlock.facing(coreState));
		if (anyFacing)
			for (Direction direction : Direction.Plane.HORIZONTAL)
				facings.add(direction);
		return new ArrayList<>(facings);
	}

	/** The way a core set down here faces, if the blueprint would rather it faced a way: the section under it. */
	@Nullable
	public Direction preferred(BlockGetter level, BlockPos core) {
		return preferred == null ? null : preferred.facing(level, core);
	}

	/** Where its core goes, set down at {@code at}: on top of a built section, square on it, so sections stack. */
	public BlockPos snap(BlockGetter level, BlockPos at) {
		return snap == null ? at : snap.core(level, at);
	}

	// ------------------------------------------------------------------------------------------------ checking

	/** A part still to build: where it is and what goes there; {@code blocked} if something else stands there. */
	public record Need(int part, BlockPos pos, @Nullable Block block, boolean blocked) {}

	/** How far a multiblock round a core is built, faced the way that matches best: what it still needs. */
	public record Plan(Direction facing, List<Need> needs, int built) {
		public boolean complete() {
			return needs.isEmpty();
		}

		/** The shell blocks still to put in, how many of each, the most first. */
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

	/** What a multiblock round the core at {@code pos} still needs, faced the way it is nearest done. */
	public Plan plan(BlockGetter level, BlockPos pos, BlockState coreState) {
		Plan best = null;
		for (Direction facing : facings(level, pos, coreState)) {
			Plan plan = plan(level, pos, facing);
			if (best == null || plan.built() > best.built())
				best = plan;
		}
		return best;
	}

	/** What a multiblock round the core at {@code pos}, faced {@code facing}, still needs. */
	public Plan plan(BlockGetter level, BlockPos pos, Direction facing) {
		BlockPos origin = origin(pos, facing);
		List<Need> needs = new ArrayList<>();
		int built = 0;
		for (int part = 0; part < parts; part++) {
			if (part == core)
				continue;
			BlockPos at = origin.offset(offset(part, facing));
			BlockState there = level.getBlockState(at);
			Block shell = shell(part);
			if (shell == null) {
				if (!there.canBeReplaced())
					needs.add(new Need(part, at, null, true));
			} else if (there.is(shell))
				built++;
			else
				needs.add(new Need(part, at, shell, !there.canBeReplaced()));
		}
		return new Plan(facing, needs, built);
	}

	/**
	 * Whether every block of a multiblock round the core at {@code pos}, faced {@code facing}, is in, and every cell
	 * left open is clear, of blocks and of anyone standing where it will stand.
	 */
	public boolean complete(Level level, BlockPos pos, Direction facing, BlockState coreState) {
		BlockPos origin = origin(pos, facing);
		for (int part = 0; part < parts; part++) {
			if (part == core)
				continue;
			BlockPos at = origin.offset(offset(part, facing));
			if (!level.isInWorldBounds(at) || !level.isLoaded(at))
				return false;
			BlockState there = level.getBlockState(at);
			Block shell = shell(part);
			if (shell != null ? !there.is(shell)
				: !there.canBeReplaced()
					|| !level.isUnobstructed(formed.state(part, facing, coreState), at, CollisionContext.empty()))
				return false;
		}
		return true;
	}

	// ------------------------------------------------------------------------------------------------ forming

	/** Builds the multiblock round the core at {@code pos} if it is all there; returns whether it did. */
	public boolean tryForm(Level level, BlockPos pos) {
		if (level.isClientSide)
			return false;
		BlockState coreState = level.getBlockState(pos);
		if (!coreState.is(coreBlock.get()))
			return false;
		for (Direction facing : facings(level, pos, coreState))
			if (complete(level, pos, facing, coreState)) {
				form(level, pos, facing, coreState);
				return true;
			}
		return false;
	}

	/** Turns every block round the core at {@code pos} into its part of the formed multiblock, faced {@code facing}. */
	public void form(Level level, BlockPos pos, Direction facing, BlockState coreState) {
		BlockPos origin = origin(pos, facing);
		for (int part = 0; part < parts; part++)
			level.setBlock(origin.offset(offset(part, facing)), formed.state(part, facing, coreState), Block.UPDATE_ALL);
		level.playSound(null, pos, SoundEvents.SMITHING_TABLE_USE, SoundSource.BLOCKS, 0.9f, 0.8f);
		level.playSound(null, pos, SoundEvents.ANVIL_PLACE, SoundSource.BLOCKS, 0.35f, 1.4f);
		Assembly.formed(level, this, origin, facing);
	}

	/** Sets the whole multiblock down formed, no questions asked, as a structure or a test would; returns its core. */
	public BlockPos build(Level level, BlockPos origin, Direction facing) {
		BlockState coreState = coreBlock.get().defaultBlockState().setValue(SectionCoreBlock.FACING, facing);
		for (int part = 0; part < parts; part++)
			level.setBlock(origin.offset(offset(part, facing)), formed.state(part, facing, coreState), Block.UPDATE_ALL);
		return origin.offset(offset(core, facing));
	}

	/** Sets down its core and shell, unformed, as a player would build it: every block but {@code skip}. */
	public BlockPos lay(Level level, BlockPos origin, Direction facing, int... skip) {
		BlockPos corePos = origin.offset(offset(core, facing));
		outer:
		for (int part = 0; part < parts; part++) {
			for (int s : skip)
				if (s == part)
					continue outer;
			BlockPos at = origin.offset(offset(part, facing));
			BlockState state = part == core ? coreBlock.get().defaultBlockState().setValue(SectionCoreBlock.FACING, facing)
				: open(part) ? Blocks.AIR.defaultBlockState() : shell(part).defaultBlockState();
			level.setBlock(at, state, Block.UPDATE_ALL);
		}
		return corePos;
	}

	/** The formed state of a part faced {@code facing}, as a plain core would build it. */
	public BlockState formedState(int part, Direction facing) {
		return formed.state(part, facing, coreBlock.get().defaultBlockState().setValue(SectionCoreBlock.FACING, facing));
	}

	/** The state a part goes back to when its multiblock comes apart: its core, a shell block, or air. */
	public BlockState unformedState(int part, Direction facing, BlockState formedState) {
		if (part == core)
			return coreBlock.get().unformed(facing, formedState);
		Block shell = shell(part);
		return shell == null ? Blocks.AIR.defaultBlockState() : shell.defaultBlockState();
	}

	// ------------------------------------------------------------------------------------------------ coming apart

	/**
	 * A formed block of it at {@code pos} is going: every other block of its multiblock turns back into what it was
	 * built from, its core into the core it was set down as. Broken at a cell left open, where nothing was built, the
	 * core comes out with it (its item is what that cell drops), or the rest, all there, would only assemble again.
	 * Not while moving (a contraption lifts its blocks one at a time), and not for a block only changing its state.
	 */
	public void removed(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
		if (moving || level.isClientSide || newState.is(state.getBlock()) || Assembly.busy())
			return;
		int part = formed.part(state);
		if (part < 0)
			return;
		Direction facing = formed.facing(state);
		BlockPos origin = pos.subtract(offset(part, facing));
		boolean coreOut = open(part);
		List<BlockPos> shells = new ArrayList<>();
		Assembly.busy(true);
		try {
			for (int other = 0; other < parts; other++) {
				BlockPos at = origin.offset(offset(other, facing));
				if (other == part)
					continue;
				BlockState there = level.getBlockState(at);
				if (formed.part(there) != other || formed.facing(there) != facing)
					continue;
				level.setBlock(at, other == core && coreOut ? Blocks.AIR.defaultBlockState()
					: unformedState(other, facing, there), Block.UPDATE_ALL);
				if (shell(other) != null)
					shells.add(at);
			}
			// pipes, girders and the like join up again with what they stand beside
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

	/**
	 * What a formed block drops: what was put in its cell, its core's item or a shell block (its core's item for a cell
	 * left open), as an explosion lets it.
	 */
	public List<ItemStack> drops(BlockState state, LootParams.Builder params) {
		int part = formed.part(state);
		ItemStack stack = part < 0 ? ItemStack.EMPTY : component(part, state);
		if (stack.isEmpty())
			return List.of();
		Float radius = params.getOptionalParameter(LootContextParams.EXPLOSION_RADIUS);
		if (radius != null && radius > 0 && params.getLevel().random.nextFloat() > 1 / radius)
			return List.of();
		return List.of(stack);
	}

	/** What was put in a formed part's cell: for a cell left open, its core, which comes out with it. */
	public ItemStack component(int part, BlockState formedState) {
		if (part == core || open(part))
			return coreBlock.get().drop(unformedState(core, formed.facing(formedState), formedState));
		Block shell = shell(part);
		return shell == null ? ItemStack.EMPTY : new ItemStack(shell);
	}

	/** The core's item, which picking any block of the formed multiblock gives. */
	public ItemStack item() {
		return new ItemStack(coreBlock.get());
	}

	// ------------------------------------------------------------------------------------------------ building

	public static final class Builder {
		private final String name;
		private final List<String> layers = new ArrayList<>();
		private final Map<Character, Supplier<? extends Block>> legend = new LinkedHashMap<>();
		private Geometry geometry;
		private Formed formed;
		private Supplier<? extends SectionCoreBlock> coreBlock;
		private boolean anyFacing;
		private Preferred preferred;
		private Snap snap;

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

		public Builder core(Supplier<? extends SectionCoreBlock> coreBlock) {
			this.coreBlock = coreBlock;
			return this;
		}

		/** Its core is off its middle: whichever way the shell is built round it, it faces that way. */
		public Builder anyFacing() {
			this.anyFacing = true;
			return this;
		}

		public Builder preferred(Preferred preferred) {
			this.preferred = preferred;
			return this;
		}

		public Builder snap(Snap snap) {
			this.snap = snap;
			return this;
		}

		public Blueprint build() {
			return new Blueprint(this);
		}
	}
}
