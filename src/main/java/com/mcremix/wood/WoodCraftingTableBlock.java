package com.mcremix.wood;

import com.mcremix.kinetics.WoodSpecies;

import net.minecraft.world.level.block.CraftingTableBlock;

/**
 * A crafting table in a wood other than oak: vanilla's, opening vanilla's crafting menu, which CraftingMenuMixin keeps
 * open while the player stands at it as it does at vanilla's.
 */
public class WoodCraftingTableBlock extends CraftingTableBlock {
	private final WoodSpecies wood;

	public WoodCraftingTableBlock(Properties properties, WoodSpecies wood) {
		super(properties);
		this.wood = wood;
	}

	public WoodSpecies wood() {
		return wood;
	}
}
