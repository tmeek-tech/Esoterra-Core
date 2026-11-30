package com.mcremix.lab;

import javax.annotation.Nullable;

import net.minecraft.nbt.CompoundTag;

/**
 * A piece of lab glass that comes away holding what it held (Taran, 2026-11-30: flasks carried with their contents, and
 * set into and taken out of the bench). Broken whole, its item keeps its liquids, the solids in it and the batch it was
 * part-way through, in its block entity's own save keys under {@code BlockEntityTag}, so set down again it holds them
 * and carries on ({@link LabGlassBlock#getDrops}, {@link LabGlassItem}). A cracked piece still shatters, spilling them.
 */
public interface KeepsContents {
	/** What it holds, written as its save writes it, or null when it holds nothing: an empty piece stacks with new ones. */
	@Nullable
	CompoundTag kept();

	/**
	 * It is about to go whole into its item: what it would have dropped loose as it went (a hot tube's catalyst, what
	 * settled in a settling flask) goes with the item instead.
	 */
	default void goesWhole() {}
}
