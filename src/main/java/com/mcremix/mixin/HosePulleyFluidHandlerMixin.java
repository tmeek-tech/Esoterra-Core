package com.mcremix.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.mcremix.fluids.OilWells;
import com.simibubi.create.content.fluids.hosePulley.HosePulleyFluidHandler;
import com.simibubi.create.content.fluids.transfer.FluidDrainingBehaviour;
import com.simibubi.create.foundation.fluid.SmartFluidTank;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;

/**
 * A hose pulley draws crude oil slowly, {@link OilWells#DRAW_PER_TICK} mB a tick however fast its pump turns: the oil
 * is thick and comes up no faster. What it can draw saves up for a second while nothing pulls on it.
 */
@Mixin(value = HosePulleyFluidHandler.class, remap = false)
public abstract class HosePulleyFluidHandlerMixin {
	@Shadow
	private SmartFluidTank internalTank;
	@Shadow
	private FluidDrainingBehaviour drainer;
	@Shadow
	private java.util.function.Supplier<BlockPos> rootPosGetter;

	@Unique
	private int esoterra_core$allowance;
	@Unique
	private long esoterra_core$countedTo = Long.MIN_VALUE;

	@ModifyVariable(method = "drainInternal", at = @At("HEAD"), argsOnly = true, ordinal = 0)
	private int esoterra_core$slowOil(int maxDrain) {
		return esoterra_core$drawingCrude() ? Math.min(maxDrain, esoterra_core$allowance()) : maxDrain;
	}

	@ModifyReturnValue(method = "drainInternal", at = @At("RETURN"))
	private FluidStack esoterra_core$countOil(FluidStack drawn, @Local(argsOnly = true) FluidAction action) {
		if (action.execute() && !drawn.isEmpty() && OilWells.isCrude(drawn.getFluid()))
			esoterra_core$allowance = Math.max(0, esoterra_core$allowance() - drawn.getAmount());
		return drawn;
	}

	@Unique
	private boolean esoterra_core$drawingCrude() {
		if (!internalTank.isEmpty())
			return OilWells.isCrude(internalTank.getFluid().getFluid());
		BlockPos root = rootPosGetter.get();
		return root != null && OilWells.isCrude(drainer.getDrainableFluid(root).getFluid());
	}

	/** What it may still draw: {@link OilWells#DRAW_PER_TICK} more each tick, saved up to a second's worth. */
	@Unique
	private int esoterra_core$allowance() {
		Level level = drainer.getWorld();
		long now = level == null ? 0 : level.getGameTime();
		if (now != esoterra_core$countedTo) {
			long ticks = esoterra_core$countedTo == Long.MIN_VALUE ? 1 : Math.max(0, now - esoterra_core$countedTo);
			esoterra_core$allowance = (int) Math.min(OilWells.SAVED_UP_TO,
				esoterra_core$allowance + Math.min(ticks, OilWells.SAVED_UP_TO) * OilWells.DRAW_PER_TICK);
			esoterra_core$countedTo = now;
		}
		return esoterra_core$allowance;
	}
}
