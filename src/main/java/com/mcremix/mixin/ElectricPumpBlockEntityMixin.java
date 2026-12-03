package com.mcremix.mixin;

import java.util.List;

import org.patryk3211.powergrid.electricity.pump.ElectricPumpBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mcremix.fluids.PvcPipes;

import net.createmod.catnip.data.Pair;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * An electric pump reaches twice as far through PVC too: Power Grid's, and this mod's iron, steel and aluminium ones
 * built on it. Its search along the pipes is its own copy of Create's pump's, so it is counted in half-blocks the same
 * way ({@link PumpBlockEntityMixin}), against its own range.
 */
@Mixin(value = ElectricPumpBlockEntity.class, remap = false)
public abstract class ElectricPumpBlockEntityMixin {
	@SuppressWarnings("unchecked")
	@WrapOperation(method = "distributePressureTo", at = @At(value = "INVOKE",
		target = "Ljava/util/List;add(Ljava/lang/Object;)Z"))
	private boolean esoterra_core$halfSteps(List<Object> frontier, Object entry, Operation<Boolean> original) {
		Pair<Integer, BlockPos> step = (Pair<Integer, BlockPos>) entry;
		BlockPos pos = step.getSecond();
		int reach = PvcPipes.reach(((BlockEntity) (Object) this).getLevel(), pos);
		return original.call(frontier, Pair.of(step.getFirst() - 1 + reach, pos));
	}

	/** As for Create's pump, from the electric pump's own configured range. */
	@ModifyVariable(method = "distributePressureTo", at = @At("LOAD"), name = "maxDistance")
	private int esoterra_core$inHalfBlocks(int maxDistance, @Local(name = "connectedPos") BlockPos next) {
		return 2 * ElectricPumpBlockEntity.getRange() + 1 - PvcPipes.reach(((BlockEntity) (Object) this).getLevel(), next);
	}
}
