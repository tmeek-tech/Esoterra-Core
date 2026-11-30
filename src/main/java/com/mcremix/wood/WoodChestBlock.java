package com.mcremix.wood;

import com.mcremix.kinetics.WoodSpecies;

import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;

/** A chest in a wood other than oak: vanilla's chest, pairing only with chests of its own wood. */
public class WoodChestBlock extends ChestBlock implements WoodenChest {
	private final WoodSpecies wood;

	public WoodChestBlock(Properties properties, WoodSpecies wood) {
		super(properties, () -> BlockEntityType.CHEST);
		this.wood = wood;
	}

	@Override
	public WoodSpecies wood() {
		return wood;
	}

	@Override
	public boolean trapped() {
		return false;
	}
}
