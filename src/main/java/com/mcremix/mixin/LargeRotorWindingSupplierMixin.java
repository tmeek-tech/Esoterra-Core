package com.mcremix.mixin;

import org.patryk3211.powergrid.electricity.sim.calculation.Precalculated;
import org.patryk3211.powergrid.kinetics.generator.inductionrotor.LargeInductionRotorBlockEntity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.mcremix.magnets.FieldMagnetBlock;
import com.mcremix.magnets.FieldMagnetBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

/**
 * A large Power Grid rotor reads its field from twelve windings two blocks out, three on each side, each looked up as
 * it is needed; this has each of those places read a field magnet too (0.130.0), its face toward the rotor.
 */
@Mixin(targets = "org.patryk3211.powergrid.kinetics.generator.inductionrotor.LargeInductionRotorBlockEntity$LazyWindingSupplier",
	remap = false)
public abstract class LargeRotorWindingSupplierMixin {
	@Shadow
	@Final
	private BlockPos pos;
	@Shadow
	@Final
	private Direction.Axis expectedAxis;
	@Shadow
	@Final
	LargeInductionRotorBlockEntity this$0;

	@Inject(method = "get()Lorg/patryk3211/powergrid/electricity/sim/calculation/Precalculated;", at = @At("RETURN"),
		cancellable = true)
	private void esoterra_core$fieldMagnet(CallbackInfoReturnable<Precalculated<Float>> cir) {
		if (cir.getReturnValue() != null)
			return;
		Level level = this$0.getLevel();
		if (level == null)
			return;
		// its face toward the rotor, along the axis a winding there would have its field
		BlockPos rotor = this$0.getBlockPos();
		int toward = rotor.get(expectedAxis) - pos.get(expectedAxis);
		if (toward == 0)
			return;
		Direction facing = Direction.fromAxisAndDirection(expectedAxis,
			toward > 0 ? Direction.AxisDirection.POSITIVE : Direction.AxisDirection.NEGATIVE);
		if (FieldMagnetBlock.faces(level.getBlockState(pos), facing)
			&& level.getBlockEntity(pos) instanceof FieldMagnetBlockEntity magnet)
			cir.setReturnValue(magnet.field());
	}
}
