package com.mcremix.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.mcremix.kiln.FurnaceLockout;
import com.mcremix.moon.Moon;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Cold furnaces do not burn fuel or cook, even when hoppers feed them. One left lit goes out. On the moon none burn.
 */
@Mixin(AbstractFurnaceBlockEntity.class)
public abstract class AbstractFurnaceBlockEntityMixin {

	@Inject(method = "serverTick", at = @At("HEAD"), cancellable = true)
	private static void esoterra_core$staysCold(Level level, BlockPos pos, BlockState state, AbstractFurnaceBlockEntity furnace,
		CallbackInfo ci) {
		// on the moon there is no air for a furnace's fire either
		if (!FurnaceLockout.isCold(state) && !Moon.isAirless(level))
			return;
		ci.cancel();
		if (state.hasProperty(AbstractFurnaceBlock.LIT) && state.getValue(AbstractFurnaceBlock.LIT))
			level.setBlock(pos, state.setValue(AbstractFurnaceBlock.LIT, false), Block.UPDATE_ALL);
	}
}
