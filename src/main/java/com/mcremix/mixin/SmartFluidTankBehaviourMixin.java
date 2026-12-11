package com.mcremix.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.mcremix.fluids.FluidHeat;
import com.mcremix.fluids.Overheating;
import com.mcremix.heat.HeatLevel;
import com.simibubi.create.foundation.blockEntity.behaviour.fluid.SmartFluidTankBehaviour;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;

/**
 * Spouts and item drains (and anything else rated that keeps its fluid in one of Create's smart tanks) overheat with a
 * fluid too hot for them in it, or crack with one too cold for them, and spill it when they give way (see
 * {@link Overheating}).
 */
@Mixin(value = SmartFluidTankBehaviour.class, remap = false)
public abstract class SmartFluidTankBehaviourMixin {
	@Unique
	private int esoterra_core$overheat;

	@Inject(method = "tick", at = @At("TAIL"))
	private void esoterra_core$overheat(CallbackInfo ci) {
		SmartFluidTankBehaviour self = (SmartFluidTankBehaviour) (Object) this;
		Level level = self.getWorld();
		BlockPos pos = self.getPos();
		if (self.blockEntity.isVirtual() || !Overheating.due(level, pos))
			return;
		BlockState state = self.blockEntity.getBlockState();
		HeatLevel ceiling = FluidHeat.ceiling(state);
		boolean cracks = FluidHeat.cracksInCold(state);
		IFluidHandler handler = ceiling == null && !cracks ? null : self.getCapability().orElse(null);
		if (handler == null) {
			esoterra_core$overheat = 0;
			return;
		}
		FluidStack tooHot = FluidStack.EMPTY, tooCold = FluidStack.EMPTY, crumbles = FluidStack.EMPTY;
		for (int tank = 0; tank < handler.getTanks(); tank++) {
			FluidStack fluid = handler.getFluidInTank(tank);
			if (fluid.isEmpty())
				continue;
			if (ceiling != null && !ceiling.isAtLeast(FluidHeat.of(fluid)) || FluidHeat.attacks(state, fluid.getFluid())) {
				tooHot = fluid.copy();
				break;
			}
			if (cracks && FluidHeat.cryogenic(fluid) && tooCold.isEmpty())
				tooCold = fluid.copy();
			// (0.124.0) gallium in aluminium
			if (FluidHeat.crumbles(state, fluid) && crumbles.isEmpty())
				crumbles = fluid.copy();
		}
		ServerLevel server = (ServerLevel) level;
		FluidStack held = !tooHot.isEmpty() ? tooHot : !tooCold.isEmpty() ? tooCold : crumbles;
		esoterra_core$overheat = Overheating.check(server, pos, state, 1, 1, !tooHot.isEmpty(), !tooCold.isEmpty(),
			!crumbles.isEmpty(), esoterra_core$overheat, () -> Overheating.giveWay(server, pos, state, held));
	}
}
