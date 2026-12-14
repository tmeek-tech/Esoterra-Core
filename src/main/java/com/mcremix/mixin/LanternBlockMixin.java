package com.mcremix.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.mcremix.lantern.Lanterns;

import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A lantern or soul lantern goes down unlit (Taran, 2026-12-14), as a campfire does: its item places the
 * {@link com.mcremix.lantern.UnlitLanternBlock} in its place, which a stick, flint and steel or a fire charge lights.
 */
@Mixin(LanternBlock.class)
public abstract class LanternBlockMixin {
	@Inject(method = "getStateForPlacement", at = @At("RETURN"), cancellable = true)
	private void esoterra_core$placedUnlit(BlockPlaceContext context, CallbackInfoReturnable<BlockState> cir) {
		BlockState state = cir.getReturnValue();
		if (state != null && Lanterns.enabled())
			cir.setReturnValue(Lanterns.unlit(state));
	}
}
