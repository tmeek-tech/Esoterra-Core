package com.mcremix.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.mcremix.kinetics.Brackets;
import com.simibubi.create.content.decoration.bracket.BracketedBlockEntityBehaviour;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A bracket fitted, taken off or weathered changes a friction point: its friction, and whether the part it is on still
 * stands. Covers every way it happens, Create's wrench included. A client told there is no bracket takes it off.
 */
@Mixin(value = BracketedBlockEntityBehaviour.class, remap = false)
public abstract class BracketedBlockEntityBehaviourMixin {
	@Shadow
	private BlockState bracket;

	/**
	 * A client told of a part with no bracket takes its bracket off too. Create writes a bracket only when there is one
	 * and reads one only when it is written, so a bracket taken off on the server alone (ground off, its block gone,
	 * burnt or melted away) stayed drawn on clients, and counted in their goggles (0.46.1).
	 */
	@Inject(method = "read", at = @At("HEAD"))
	private void esoterra_core$noneWritten(CompoundTag nbt, boolean clientPacket, CallbackInfo ci) {
		if (clientPacket && !nbt.contains("Bracket"))
			bracket = null;
	}

	@Inject(method = "applyBracket", at = @At("TAIL"))
	private void esoterra_core$fitted(BlockState state, CallbackInfo ci) {
		Brackets.changed((BracketedBlockEntityBehaviour) (Object) this);
	}

	@Inject(method = "removeBracket", at = @At("RETURN"))
	private void esoterra_core$removed(boolean inOnReplacedContext, CallbackInfoReturnable<BlockState> cir) {
		if (cir.getReturnValue() != null && !inOnReplacedContext)
			Brackets.changed((BracketedBlockEntityBehaviour) (Object) this);
	}
}
