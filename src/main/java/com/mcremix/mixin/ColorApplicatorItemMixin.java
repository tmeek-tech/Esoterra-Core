package com.mcremix.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.mcremix.colour.ColourBlocks;
import com.mcremix.colour.NewColour;

import appeng.api.config.Actionable;
import appeng.api.stacks.AEItemKey;
import appeng.items.tools.powered.ColorApplicatorItem;
import appeng.me.cells.BasicCellHandler;
import appeng.me.helpers.BaseActionSource;
import net.minecraft.world.item.ItemStack;

/**
 * Applied Energistics' Color Applicator holds 27 kinds of dye and paint, which was all of them with ten to spare. It has as
 * much more room now as there are new colours (0.166.0), and the full one on the creative tab has them all.
 */
@Pseudo
@Mixin(value = ColorApplicatorItem.class, remap = false)
public abstract class ColorApplicatorItemMixin {
	@ModifyConstant(method = "getTotalTypes", constant = @Constant(intValue = 27), remap = false, require = 0)
	private int esoterra_core$roomForAll(int kinds) {
		return kinds + NewColour.values().length;
	}

	@Inject(method = "createFullColorApplicator", at = @At("RETURN"), remap = false, require = 0)
	private static void esoterra_core$fillWithAll(CallbackInfoReturnable<ItemStack> cir) {
		var held = BasicCellHandler.INSTANCE.getCellInventory(cir.getReturnValue(), null);
		for (NewColour colour : NewColour.values())
			held.insert(AEItemKey.of(ColourBlocks.of(colour).dye.get()), 128, Actionable.MODULATE, new BaseActionSource());
	}
}
