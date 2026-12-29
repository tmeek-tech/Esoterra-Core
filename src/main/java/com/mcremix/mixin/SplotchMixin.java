package com.mcremix.mixin;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import appeng.api.util.AEColor;
import appeng.helpers.Splotch;
import net.minecraft.network.FriendlyByteBuf;

/**
 * A splash of paint is saved and sent in two bytes, with room in them for sixteen colours, and with this mod's there are more
 * ({@link AEColorMixin}): the colour goes in a byte of its own after them.
 */
@Pseudo
@Mixin(value = Splotch.class, remap = false)
public abstract class SplotchMixin {
	@Shadow @Final @Mutable private AEColor color;

	@Inject(method = "<init>(Lnet/minecraft/network/FriendlyByteBuf;)V", at = @At("RETURN"), remap = false)
	private void esoterra_core$readColour(FriendlyByteBuf data, CallbackInfo ci) {
		AEColor[] all = AEColor.values();
		int at = data.readByte();
		if (at >= 0 && at < all.length)
			color = all[at];
	}

	/** The old place for it, which a bigger number would run out of into the bit that says whether it glows. */
	@Redirect(method = "writeToStream", at = @At(value = "INVOKE", target = "Lappeng/api/util/AEColor;ordinal()I"), remap = false)
	private int esoterra_core$fits(AEColor colour) {
		return colour.ordinal() & 15;
	}

	@Inject(method = "writeToStream", at = @At("RETURN"), remap = false)
	private void esoterra_core$writeColour(FriendlyByteBuf stream, CallbackInfo ci) {
		stream.writeByte(color.ordinal());
	}
}
