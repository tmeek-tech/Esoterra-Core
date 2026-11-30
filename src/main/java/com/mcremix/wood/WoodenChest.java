package com.mcremix.wood;

import com.mcremix.kinetics.WoodSpecies;

/**
 * A chest or trapped chest in a wood other than oak, whose are vanilla's. It is vanilla's chest in all but its wood: it
 * keeps vanilla's block entity (BlockEntityTypeMixin lets it stand in ours), so hoppers, funnels, comparators and
 * contraptions take it as a chest, and only how it is drawn changes (ChestRendererMixin, WoodChestItemRenderer).
 */
public interface WoodenChest {
	WoodSpecies wood();

	boolean trapped();
}
