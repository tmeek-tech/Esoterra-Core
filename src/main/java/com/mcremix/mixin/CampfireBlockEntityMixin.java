package com.mcremix.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.mcremix.kiln.CampfireBurnout;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.CampfireBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Keeps a campfire's burning and burns it out ({@link CampfireBurnout}, 0.155.0). */
@Mixin(CampfireBlockEntity.class)
public abstract class CampfireBlockEntityMixin implements CampfireBurnout.Burning {
	@Unique
	private long esoterra_core$litAt = CampfireBurnout.UNSET;
	@Unique
	private long esoterra_core$burnsOutAt = CampfireBurnout.UNSET;

	@Override
	public long esoterra_core$litAt() {
		return esoterra_core$litAt;
	}

	@Override
	public long esoterra_core$burnsOutAt() {
		return esoterra_core$burnsOutAt;
	}

	@Override
	public void esoterra_core$setBurning(long litAt, long burnsOutAt) {
		esoterra_core$litAt = litAt;
		esoterra_core$burnsOutAt = burnsOutAt;
	}

	@Inject(method = "cookTick", at = @At("HEAD"), cancellable = true)
	private static void esoterra_core$burn(Level level, BlockPos pos, BlockState state, CampfireBlockEntity campfire,
		CallbackInfo ci) {
		if (CampfireBurnout.burnTick(level, pos, state, campfire))
			ci.cancel();
	}

	@Inject(method = "cooldownTick", at = @At("HEAD"))
	private static void esoterra_core$cold(Level level, BlockPos pos, BlockState state, CampfireBlockEntity campfire,
		CallbackInfo ci) {
		CampfireBurnout.coldTick(campfire);
	}

	@Inject(method = "load", at = @At("TAIL"))
	private void esoterra_core$load(CompoundTag tag, CallbackInfo ci) {
		esoterra_core$litAt = tag.contains("esoterra_core:lit_at") ? tag.getLong("esoterra_core:lit_at")
			: CampfireBurnout.UNSET;
		esoterra_core$burnsOutAt = tag.contains("esoterra_core:burns_out_at")
			? tag.getLong("esoterra_core:burns_out_at") : CampfireBurnout.UNSET;
	}

	@Inject(method = "saveAdditional", at = @At("TAIL"))
	private void esoterra_core$save(CompoundTag tag, CallbackInfo ci) {
		if (esoterra_core$litAt != CampfireBurnout.UNSET) {
			tag.putLong("esoterra_core:lit_at", esoterra_core$litAt);
			tag.putLong("esoterra_core:burns_out_at", esoterra_core$burnsOutAt);
		}
	}
}
