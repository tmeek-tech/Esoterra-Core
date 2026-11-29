package com.mcremix.mixin;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.mcremix.fluids.OpenEndStream;
import com.mcremix.fluids.PipeStreams;
import com.simibubi.create.content.fluids.OpenEndedPipe;

import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;

/**
 * What goes into an open pipe end ({@link OpenEndStream}): how hard Create's network pushes it each tick, which is how
 * hard the stream is thrown, steady through the tick after each bucket when the end takes a single mB, and for a potion,
 * which it lets out a mB at a time; and Create's splash effects, which work on what is in front of the end, work where
 * the stream lands instead ({@link PipeStreams}).
 */
@Mixin(targets = "com.simibubi.create.content.fluids.OpenEndedPipe$OpenEndFluidHandler", remap = false)
public abstract class OpenEndFluidHandlerMixin {
	@Shadow
	@Final
	OpenEndedPipe this$0;

	@Unique
	private int mcremix$offered;
	@Unique
	private long mcremix$offeredAt = OpenEndStream.NEVER, mcremix$toldAt = OpenEndStream.NEVER;

	/**
	 * Create's network asks first what the end would take of what it can push, then pushes only that: the asking is how
	 * hard it is pushed. Right after the end lets a bucket out it takes a single mB, and a potion only ever one.
	 */
	@Inject(method = "fill", at = @At("HEAD"))
	private void mcremix$offered(FluidStack resource, FluidAction action, CallbackInfoReturnable<Integer> cir) {
		if (!action.simulate() || this$0.getWorld() == null)
			return;
		long now = this$0.getWorld().getGameTime();
		if (mcremix$offeredAt != now)
			mcremix$offered = 0;
		// asked again in the same tick, it is asked what it would take in all
		mcremix$offered = Math.max(mcremix$offered, resource.getAmount());
		mcremix$offeredAt = now;
	}

	@Inject(method = "fill", at = @At("RETURN"))
	private void mcremix$poured(FluidStack resource, FluidAction action, CallbackInfoReturnable<Integer> cir) {
		Level world = this$0.getWorld();
		if (!action.execute() || cir.getReturnValueI() <= 0 || world == null || world.isClientSide)
			return;
		OpenEndStream stream = ((OpenEndStream.Holder) this$0).mcremix$stream();
		long now = world.getGameTime();
		if (mcremix$offeredAt != now) {
			// filled without being asked: what went in is all there is to go by
			stream.poured(world, resource, cir.getReturnValueI());
		} else if (mcremix$toldAt != now) {
			// the push this tick, told once however many fills it took
			mcremix$toldAt = now;
			stream.poured(world, resource, Math.max(mcremix$offered, cir.getReturnValueI()));
		}
	}

	@ModifyArg(method = "fill", at = @At(value = "INVOKE",
		target = "Lcom/simibubi/create/api/effect/OpenPipeEffectHandler;apply(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/phys/AABB;Lnet/minecraftforge/fluids/FluidStack;)V"),
		index = 1)
	private AABB mcremix$whereItLands(AABB aoe) {
		if (this$0.getWorld() == null || this$0.getWorld().isClientSide)
			return aoe;
		return ((OpenEndStream.Holder) this$0).mcremix$stream().effectArea(this$0.getWorld(), aoe);
	}
}
