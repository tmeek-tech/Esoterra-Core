package com.mcremix.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mcremix.wood.WoodChestBlock;

import net.minecraft.world.entity.ai.goal.CatSitOnBlockGoal;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Cats sit on a closed chest of any wood, as they do on vanilla's (not on a trapped chest, as vanilla's don't). */
@Mixin(CatSitOnBlockGoal.class)
public abstract class CatSitOnBlockGoalMixin {
	@WrapOperation(method = "isValidTarget", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/world/level/block/state/BlockState;is(Lnet/minecraft/world/level/block/Block;)Z"))
	private boolean esoterra_core$woodChests(BlockState state, Block block, Operation<Boolean> original) {
		return original.call(state, block) || block == Blocks.CHEST && state.getBlock() instanceof WoodChestBlock;
	}
}
