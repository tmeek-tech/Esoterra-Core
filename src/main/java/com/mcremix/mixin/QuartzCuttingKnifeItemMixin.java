package com.mcremix.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.mcremix.energistics.Retired;

import appeng.items.tools.quartz.QuartzCuttingKnifeItem;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/**
 * In the hand, a quartz cutting knife cuts name presses, for an inscriber that is gone ({@link Retired}): it opens nothing
 * now, and only cuts cable anchors on a crafting table.
 */
@Pseudo
@Mixin(QuartzCuttingKnifeItem.class)
public abstract class QuartzCuttingKnifeItemMixin {
	@Inject(method = "useOn", at = @At("HEAD"), cancellable = true, require = 0)
	private void esoterra_core$cutsNoNames(UseOnContext context, CallbackInfoReturnable<InteractionResult> cir) {
		cir.setReturnValue(InteractionResult.PASS);
	}

	@Inject(method = "use", at = @At("HEAD"), cancellable = true, require = 0)
	private void esoterra_core$cutsNoNames(Level level, Player player, InteractionHand hand,
		CallbackInfoReturnable<InteractionResultHolder<ItemStack>> cir) {
		cir.setReturnValue(InteractionResultHolder.pass(player.getItemInHand(hand)));
	}
}
