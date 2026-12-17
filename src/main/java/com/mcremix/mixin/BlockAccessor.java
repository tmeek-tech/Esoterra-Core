package com.mcremix.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import net.minecraft.world.level.block.Block;

/** Sets the lang key a block (and its item) is named by: Create's industrial iron is plate steel ({@code PlateSteel}). */
@Mixin(Block.class)
public interface BlockAccessor {
	@Accessor("descriptionId")
	void esoterra_core$setDescriptionId(String id);
}
