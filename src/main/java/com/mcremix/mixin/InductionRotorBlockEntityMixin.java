package com.mcremix.mixin;

import org.patryk3211.powergrid.electricity.sim.calculation.Precalculated;
import org.patryk3211.powergrid.electricity.sim.calculation.PrecalculatedN;
import org.patryk3211.powergrid.electricity.sim.calculation.StampedSupplier;
import org.patryk3211.powergrid.kinetics.generator.inductionrotor.InductionRotorBlock;
import org.patryk3211.powergrid.kinetics.generator.inductionrotor.InductionRotorBlockEntity;
import org.patryk3211.powergrid.kinetics.generator.winding.WindingBlock;
import org.patryk3211.powergrid.kinetics.generator.winding.WindingBlockEntity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.mcremix.magnets.FieldMagnetBlock;
import com.mcremix.magnets.FieldMagnetBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A Power Grid rotor reads its field from the windings on its four sides; this has it read a field magnet there too
 * (0.130.0, card 79's pick), facing it, as it would a winding. The large rotor reads its own ring further out
 * ({@link LargeRotorWindingSupplierMixin}).
 */
@Mixin(value = InductionRotorBlockEntity.class, remap = false)
public abstract class InductionRotorBlockEntityMixin {
	@Shadow
	@Final
	public PrecalculatedN<Float, StampedSupplier<Precalculated<Float>>> totalField;

	@SuppressWarnings("unchecked")
	@Inject(method = "neighborsChanged", at = @At("TAIL"))
	private void esoterra_core$fieldMagnets(CallbackInfo ci) {
		BlockEntity self = (BlockEntity) (Object) this;
		Level level = self.getLevel();
		if (level == null)
			return;
		BlockPos pos = self.getBlockPos();
		Direction.Axis axis = self.getBlockState().getValue(InductionRotorBlock.AXIS);
		StampedSupplier<Precalculated<Float>>[] deps = new StampedSupplier[4];
		boolean magnets = false;
		int index = -1;
		for (Direction side : Direction.values()) {
			if (side.getAxis() == axis)
				continue;
			index++;
			BlockPos at = pos.relative(side);
			BlockState other = level.getBlockState(at);
			BlockEntity be = level.getBlockEntity(at);
			if (other.getBlock() instanceof WindingBlock winding && winding.getMagneticAxis(other) == side.getAxis()) {
				if (be instanceof WindingBlockEntity wbe)
					deps[index] = wbe::fieldStrengthCalc;
			} else if (FieldMagnetBlock.faces(other, side.getOpposite()) && be instanceof FieldMagnetBlockEntity magnet) {
				deps[index] = magnet::field;
				magnets = true;
			}
		}
		if (magnets)
			totalField.updateDependency(deps);
	}
}
