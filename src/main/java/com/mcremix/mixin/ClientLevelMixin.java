package com.mcremix.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.mcremix.client.HighSky;
import com.mcremix.client.VatLook;
import com.mcremix.client.uv.UvLampClient;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * A block changing beside or under a vat's scaffolding has the whole vat drawn again, so its outlet's pipes reach
 * what is there now from wherever they start ({@link VatLook#blockChanged}). Minecraft only builds again the blocks
 * next to the one that changed, which leaves the rest of a pipe across the vat as it was.
 * <p>
 * Over Earth, high enough up, the sky goes black and the stars come out ({@link HighSky}).
 * <p>
 * What gives off ultraviolet by itself is looked round again when a block near it changes ({@link UvLampClient#blockChanged}).
 */
@Mixin(ClientLevel.class)
public abstract class ClientLevelMixin {
	/** Above about y 350 over Earth the sky goes dark toward black, climbing in a rocket ({@link HighSky}). */
	@Inject(method = "getSkyColor", at = @At("RETURN"), cancellable = true)
	private void esoterra_core$darkenAloft(Vec3 pos, float partialTick, CallbackInfoReturnable<Vec3> cir) {
		float dark = HighSky.darkness((ClientLevel) (Object) this, pos.y);
		if (dark > 0)
			cir.setReturnValue(cir.getReturnValue().scale(1 - dark));
	}

	/** ... and the stars come out, by day as by night. */
	@Inject(method = "getStarBrightness", at = @At("RETURN"), cancellable = true)
	private void esoterra_core$starsAloft(float partialTick, CallbackInfoReturnable<Float> cir) {
		float dark = HighSky.darkness((ClientLevel) (Object) this);
		if (dark > cir.getReturnValueF())
			cir.setReturnValue(dark);
	}

	@Inject(method = "sendBlockUpdated", at = @At("HEAD"))
	private void esoterra_core$redrawVat(BlockPos pos, BlockState oldState, BlockState newState, int flags,
		CallbackInfo ci) {
		VatLook.blockChanged((ClientLevel) (Object) this, pos);
		UvLampClient.blockChanged(pos);
	}
}
