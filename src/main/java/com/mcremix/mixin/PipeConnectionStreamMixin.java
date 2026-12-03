package com.mcremix.mixin;

import java.util.Optional;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.mcremix.client.fluids.PipeStreamsClient;
import com.mcremix.fluids.OpenEndStream;
import com.simibubi.create.content.fluids.FlowSource;
import com.simibubi.create.content.fluids.OpenEndedPipe;
import com.simibubi.create.content.fluids.PipeConnection;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraftforge.fluids.FluidStack;

/**
 * On the client, an open pipe end that throws a stream ({@link OpenEndStream}) throws it as drops
 * ({@link PipeStreamsClient}), in place of Create's few drops poured just in front of the end.
 */
@Mixin(value = PipeConnection.class, remap = false)
public abstract class PipeConnectionStreamMixin {
	@Shadow
	public Direction side;
	@Shadow
	Optional<FlowSource> source;
	@Shadow
	Optional<PipeConnection.Flow> flow;

	@Inject(method = "spawnParticles", at = @At("HEAD"), cancellable = true)
	private void esoterra_core$stream(Level world, BlockPos pos, FluidStack fluid, CallbackInfo ci) {
		int rate = esoterra_core$rate(world);
		if (rate > 0 && PipeStreamsClient.pouring(world, pos, side, fluid, rate))
			ci.cancel();
	}

	@Inject(method = "spawnSplashOnRim", at = @At("HEAD"), cancellable = true)
	private void esoterra_core$noRimSplash(Level world, BlockPos pos, FluidStack fluid, CallbackInfo ci) {
		if (esoterra_core$rate(world) > 0 && PipeStreamsClient.drawn(world, pos, side))
			ci.cancel();
	}

	/** How fast fluid goes out of this open end, as the server last said, or 0: no open end, or nothing going out. */
	@Unique
	private int esoterra_core$rate(Level world) {
		if (world == null || !world.isClientSide || !(source.orElse(null) instanceof OpenEndedPipe end))
			return 0;
		PipeConnection.Flow going = flow.orElse(null);
		if (going == null || going.inbound)
			return 0;
		return ((OpenEndStream.Holder) end).esoterra_core$stream().rate(world);
	}
}
