package com.mcremix.wood;

import com.mcremix.kinetics.WoodSpecies;

import net.minecraft.world.level.block.TrappedChestBlock;

/** A trapped chest in a wood other than oak: vanilla's, giving off redstone while it is open. */
public class WoodTrappedChestBlock extends TrappedChestBlock implements WoodenChest {
	private final WoodSpecies wood;

	public WoodTrappedChestBlock(Properties properties, WoodSpecies wood) {
		super(properties);
		this.wood = wood;
	}

	@Override
	public WoodSpecies wood() {
		return wood;
	}

	@Override
	public boolean trapped() {
		return true;
	}
}
