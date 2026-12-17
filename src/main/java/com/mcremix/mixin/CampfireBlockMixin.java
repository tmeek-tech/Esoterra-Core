package com.mcremix.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.mcremix.kiln.CampfireBurnout;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * A campfire goes down unlit (Taran's card, 2026-12-01), its wood waiting for a flame as a Furnace's fuel does: a stick
 * rubbed on it ({@link com.mcremix.kiln.FireByFriction}), flint and steel or a fire charge lights it. This is any
 * campfire set down by a player or a Deployer; one built into a structure is as the structure has it.
 */
@Mixin(CampfireBlock.class)
public abstract class CampfireBlockMixin {
	@Inject(method = "getStateForPlacement", at = @At("RETURN"), cancellable = true)
	private void esoterra_core$placedUnlit(BlockPlaceContext context, CallbackInfoReturnable<BlockState> cir) {
		BlockState state = cir.getReturnValue();
		if (state != null && state.hasProperty(CampfireBlock.LIT))
			cir.setReturnValue(state.setValue(CampfireBlock.LIT, false));
	}

	/** A log on a lit campfire keeps it burning ({@link CampfireBurnout}, 0.155.0). */
	@Inject(method = "use", at = @At("HEAD"), cancellable = true)
	private void esoterra_core$addLog(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
		BlockHitResult hit, CallbackInfoReturnable<InteractionResult> cir) {
		InteractionResult result = CampfireBurnout.addLog(state, level, pos, player, hand);
		if (result != null)
			cir.setReturnValue(result);
	}
}
