package com.mcremix.wood;

import com.mcremix.kinetics.WoodSpecies;

import net.minecraft.world.level.block.BarrelBlock;

/**
 * A barrel in a wood other than spruce, whose is vanilla's (0.73.0): vanilla's in all but its wood, holding its things
 * in vanilla's barrel block entity (BlockEntityTypeMixin) and a fisherman's workplace as vanilla's is (PoiTypesMixin).
 */
public class WoodBarrelBlock extends BarrelBlock {
	private final WoodSpecies wood;

	public WoodBarrelBlock(Properties properties, WoodSpecies wood) {
		super(properties);
		this.wood = wood;
	}

	public WoodSpecies wood() {
		return wood;
	}
}
