package com.mcremix.mixin;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mcremix.fluids.FluidPartMaterial;
import com.mcremix.fluids.Leaks;
import com.mcremix.fluids.RatedPumpBlock;
import com.mcremix.fluids.RatedPumpBlockEntity;
import com.simibubi.create.content.fluids.FluidNetwork;

import net.createmod.catnip.math.BlockFace;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;

/**
 * A line with a brass pipe in it moves half as much fluid each tick, and with a glass one a quarter: the slowest pipe
 * sets its pace ({@link FluidPartMaterial#slowdown}). A brass pump in it lets no more through a tick than its handwheel
 * is set to ({@link RatedPumpBlockEntity}), read afresh every tick. And every rusted-through iron pipe or pump in it
 * leaks, the line losing what leaks from where it draws ({@link Leaks}). Which pipes a line reaches only changes as it
 * spreads, so they are looked over again when it has grown, and now and then for rust.
 */
@Mixin(value = FluidNetwork.class, remap = false)
public abstract class FluidNetworkMixin {
	@Shadow
	Level world;
	@Shadow
	BlockFace start;
	@Shadow
	Set<BlockPos> visited;
	@Shadow
	LazyOptional<IFluidHandler> source;
	@Shadow
	FluidStack fluid;

	@Unique
	private int esoterra_core$lookedOver = -1;
	@Unique
	private long esoterra_core$rustCheckedAt = Long.MIN_VALUE;
	@Unique
	private int esoterra_core$slowdown = 1;
	@Unique
	private List<BlockPos> esoterra_core$leaking = List.of();
	@Unique
	private List<BlockPos> esoterra_core$throttles = List.of();
	@Unique
	private int esoterra_core$gasHeld;

	@ModifyExpressionValue(method = "tick", at = @At(value = "FIELD", opcode = Opcodes.GETFIELD,
		target = "Lcom/simibubi/create/content/fluids/FluidNetwork;transferSpeed:I"))
	private int esoterra_core$slowed(int speed) {
		esoterra_core$lookOver();
		int slowed = esoterra_core$slowdown > 1 ? Math.max(1, speed / esoterra_core$slowdown) : speed;
		for (BlockPos pos : esoterra_core$throttles)
			if (world.isLoaded(pos) && world.getBlockEntity(pos) instanceof RatedPumpBlockEntity pump)
				slowed = Math.min(slowed, pump.maxFlow());
		return slowed;
	}

	@Inject(method = "tick", at = @At("RETURN"))
	private void esoterra_core$leak(CallbackInfo ci) {
		if (fluid.isEmpty() || !(world instanceof ServerLevel level) || !Leaks.losesFluid())
			return;
		esoterra_core$lookOver();
		if (esoterra_core$leaking.isEmpty())
			return;
		// scraped, cleaned or waxed since the line was looked over, a pipe stops at once
		esoterra_core$leaking.removeIf(pos -> !level.isLoaded(pos) || !Leaks.leaks(level.getBlockState(pos)));
		if (esoterra_core$leaking.isEmpty())
			return;
		IFluidHandler handler = source.orElse(null);
		if (handler == null)
			return;
		FluidStack lost = handler.drain(new FluidStack(fluid, esoterra_core$leaking.size() * Leaks.PER_TICK),
			FluidAction.EXECUTE);
		esoterra_core$gasHeld = Leaks.escape(level, esoterra_core$leaking, lost, esoterra_core$gasHeld);
	}

	@Unique
	private void esoterra_core$lookOver() {
		long now = world.getGameTime();
		if (visited.size() == esoterra_core$lookedOver && now - esoterra_core$rustCheckedAt < Leaks.INTERVAL)
			return;
		esoterra_core$lookedOver = visited.size();
		esoterra_core$rustCheckedAt = now;
		int slowdown = 1;
		List<BlockPos> leaking = new ArrayList<>();
		List<BlockPos> throttles = new ArrayList<>();
		List<BlockPos> line = new ArrayList<>(visited);
		if (start != null && !visited.contains(start.getPos()))
			line.add(start.getPos());
		for (BlockPos pos : line) {
			if (!world.isLoaded(pos))
				continue;
			BlockState state = world.getBlockState(pos);
			FluidPartMaterial material = FluidPartMaterial.of(state);
			if (material == null)
				continue;
			slowdown = Math.max(slowdown, material.slowdown());
			if (Leaks.leaks(state))
				leaking.add(pos);
			if (state.getBlock() instanceof RatedPumpBlock.Throttled)
				throttles.add(pos);
		}
		esoterra_core$slowdown = slowdown;
		esoterra_core$leaking = leaking;
		esoterra_core$throttles = throttles;
	}
}
