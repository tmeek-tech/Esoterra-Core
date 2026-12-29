package com.mcremix.ores;

import java.util.List;

import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Esoterra: Depths' caves of single elements (its 0.47.0): halls of kunzite and grottoes of lilac mica in its Blue
 * Reaches, hollows of pitchblende in its Wasteland's Ash Hollows (the Deep Gardens before its 0.48.6), and reefs of
 * chromite, nickel and cobalt in its Basalt Galleries. Where they are, lithium, rubidium, caesium, chromium, nickel and
 * pitchblende's elements come from them instead of from this mod's own ore bodies (Taran's card, 2026-12-28), which
 * stay as they were for a game without that mod, or with one from before them. Recipes ask the same with a condition
 * on the same block (tools/gen_element_caves.py), the quest book has its own pages for it ({@link
 * com.mcremix.compat.QuestBook}), and what is left with no source goes from the creative tabs and JEI ({@link
 * com.mcremix.compat.Leftovers}).
 */
public final class ElementCaves {
	/** The mod whose caves they are, and a block of theirs that no version of it before them has. */
	public static final String DEPTHS = "esoterra_depths";
	public static final ResourceLocation SIGN = new ResourceLocation(DEPTHS, "pitchblende");
	/** The minerals they hold: this mod's own of these are in the ground only where there are no such caves. */
	public static final List<Mineral> MINERALS = List.of(Mineral.SPODUMENE, Mineral.LEPIDOLITE, Mineral.POLLUCITE,
		Mineral.URANINITE, Mineral.CHROMITE, Mineral.PENTLANDITE);

	private ElementCaves() {}

	/** Whether this game has them. Asked once the blocks are registered, and the same from then on. */
	public static boolean there() {
		return There.YES;
	}

	private static final class There {
		static final boolean YES = ForgeRegistries.BLOCKS.containsKey(SIGN);
	}
}
