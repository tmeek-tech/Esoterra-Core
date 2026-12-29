package com.mcremix.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.mcremix.energistics.CableColours;

import appeng.api.util.AEColor;
import appeng.items.tools.powered.BlockRecolorer;
import net.minecraft.world.level.block.Block;

/** Applied Energistics' Color Applicator dyes glass, wool and the rest to and from the new colours too (0.166.0). */
@Pseudo
@Mixin(value = BlockRecolorer.class, remap = false)
public abstract class BlockRecolorerMixin {
	@Inject(method = "recolor", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
	private static void esoterra_core$recolour(Block block, AEColor colour, CallbackInfoReturnable<Block> cir) {
		Block dyed = CableColours.dyed(block, colour.dye);
		if (dyed != null)
			cir.setReturnValue(dyed);
	}
}
