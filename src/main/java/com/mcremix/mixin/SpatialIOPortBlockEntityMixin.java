package com.mcremix.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.mcremix.energistics.SpatialBank;

import appeng.blockentity.spatial.SpatialIOPortBlockEntity;
import net.minecraft.nbt.CompoundTag;

/** A Spatial IO Port keeps the power it folds rooms away with itself ({@link SpatialBank}). */
@Pseudo
@Mixin(SpatialIOPortBlockEntity.class)
public abstract class SpatialIOPortBlockEntityMixin implements SpatialBank.Holder {
	@Unique private static final String esoterra_core$BANKED = "esoterra_core:Banked";
	@Unique private double esoterra_core$banked;

	@Override
	public double esoterra_core$banked() {
		return esoterra_core$banked;
	}

	@Override
	public void esoterra_core$bank(double power) {
		esoterra_core$banked = power;
	}

	@Inject(method = "saveAdditional", at = @At("TAIL"))
	private void esoterra_core$saveBank(CompoundTag tag, CallbackInfo ci) {
		tag.putDouble(esoterra_core$BANKED, esoterra_core$banked);
	}

	@Inject(method = "loadTag", at = @At("TAIL"), remap = false)
	private void esoterra_core$loadBank(CompoundTag tag, CallbackInfo ci) {
		esoterra_core$banked = tag.getDouble(esoterra_core$BANKED);
	}

	@Inject(method = "transition", at = @At("HEAD"), cancellable = true, remap = false)
	private void esoterra_core$payFromTheBank(CallbackInfo ci) {
		SpatialBank.fold((SpatialIOPortBlockEntity) (Object) this);
		ci.cancel();
	}
}
