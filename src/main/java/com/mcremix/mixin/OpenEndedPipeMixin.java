package com.mcremix.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mcremix.fluids.OpenEndStream;
import com.mcremix.fluids.PipeStreams;
import com.mcremix.fluids.WildWater;
import com.simibubi.create.content.fluids.FlowSource;
import com.simibubi.create.content.fluids.OpenEndedPipe;
import com.simibubi.create.foundation.fluid.FluidHelper;

import net.createmod.catnip.math.BlockFace;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraftforge.fluids.FluidStack;

/**
 * A pump drawing water through an open pipe end in the sea draws salt water, and where it snows cold water. A liquid
 * pushed out of one leaves as a stream (0.50.0, {@link PipeStreams}): each bucket's worth goes where the stream lands
 * instead of in front of the end, and the end tells the players near how fast it is going out, so they see it thrown
 * that far ({@link OpenEndStream}).
 */
@Mixin(value = OpenEndedPipe.class, remap = false)
public abstract class OpenEndedPipeMixin extends FlowSource implements OpenEndStream.Holder {
	@Shadow
	private Level world;
	@Shadow
	private BlockPos pos;
	@Shadow
	private BlockPos outputPos;

	@Unique
	private OpenEndStream mcremix$stream;

	private OpenEndedPipeMixin(BlockFace location) {
		super(location);
	}

	@Override
	public OpenEndStream mcremix$stream() {
		if (mcremix$stream == null) {
			BlockPos d = outputPos.subtract(pos);
			mcremix$stream = new OpenEndStream(pos, Direction.fromDelta(d.getX(), d.getY(), d.getZ()));
		}
		return mcremix$stream;
	}

	@ModifyExpressionValue(method = "removeFluidFromSpace", at = @At(value = "NEW", target = "net/minecraftforge/fluids/FluidStack"))
	private FluidStack mcremix$wildWater(FluidStack drawn) {
		OpenEndedPipe pipe = (OpenEndedPipe) (Object) this;
		return WildWater.drawn(pipe.getWorld(), pipe.getOutputPos(), drawn);
	}

	@Inject(method = "provideFluidToSpace", at = @At("HEAD"), cancellable = true)
	private void mcremix$thrown(FluidStack fluid, boolean simulate, CallbackInfoReturnable<Boolean> cir) {
		if (world instanceof ServerLevel level && level.isLoaded(outputPos)
			&& PipeStreams.throwsInto(level, outputPos, fluid)
			&& FluidHelper.hasBlockState(fluid.getFluid()))
			cir.setReturnValue(mcremix$stream().provide(level, fluid, simulate));
	}

	/** Every tick something flows out of the end (or in, which it ignores). */
	@Override
	public void whileFlowPresent(Level level, boolean pulling) {
		super.whileFlowPresent(level, pulling);
		if (!pulling)
			mcremix$stream().tick(level);
	}

	@Inject(method = "serializeNBT", at = @At("RETURN"))
	private void mcremix$writeStream(CallbackInfoReturnable<CompoundTag> cir) {
		mcremix$stream().write(cir.getReturnValue());
	}

	@Inject(method = "fromNBT", at = @At("RETURN"))
	private static void mcremix$readStream(CompoundTag compound, BlockPos blockEntityPos,
		CallbackInfoReturnable<OpenEndedPipe> cir) {
		((OpenEndStream.Holder) cir.getReturnValue()).mcremix$stream().read(compound);
	}
}
