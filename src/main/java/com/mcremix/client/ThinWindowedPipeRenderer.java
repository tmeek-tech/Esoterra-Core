package com.mcremix.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.content.fluids.FluidTransportBehaviour;
import com.simibubi.create.content.fluids.PipeConnection.Flow;
import com.simibubi.create.content.fluids.pipes.StraightPipeBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.blockEntity.renderer.SafeBlockEntityRenderer;
import com.simibubi.create.foundation.fluid.FluidRenderer;

import net.createmod.catnip.animation.LerpedFloat;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraftforge.fluids.FluidStack;

/**
 * What flows through a brass windowed pipe, drawn as Create draws it through its glass pipe
 * ({@code TransparentStraightPipeRenderer}) but as much thinner as the pipe is ({@link ThinPipeModel#squeeze}): Create's
 * stream, three pixels from the middle, would lie on a brass pipe's wall.
 */
public class ThinWindowedPipeRenderer extends SafeBlockEntityRenderer<StraightPipeBlockEntity> {
	/** How far the stream's sides lie from the middle, as Create's three pixels in its pipe come in a brass one. */
	public static final float RADIUS = (float) (ThinPipeModel.squeeze(.5 + 3 / 16d) - .5);

	public ThinWindowedPipeRenderer(BlockEntityRendererProvider.Context context) {
	}

	@Override
	protected void renderSafe(StraightPipeBlockEntity be, float partialTicks, PoseStack ms, MultiBufferSource buffer,
		int light, int overlay) {
		FluidTransportBehaviour pipe = be.getBehaviour(FluidTransportBehaviour.TYPE);
		if (pipe == null)
			return;
		for (Direction side : Direction.values()) {
			Flow flow = pipe.getFlow(side);
			if (flow == null)
				continue;
			FluidStack fluid = flow.fluid;
			LerpedFloat progress = flow.progress;
			if (fluid.isEmpty() || progress == null)
				continue;
			float value = progress.getValue(partialTicks);
			// as Create's: a stream that has reached its end stops a hair short of it unless it goes on beyond
			if (value == 1) {
				if (flow.inbound) {
					if (pipe.getFlow(side.getOpposite()) == null)
						value -= 1e-6f;
				} else {
					FluidTransportBehaviour next = BlockEntityBehaviour.get(be.getLevel(), be.getBlockPos().relative(side),
						FluidTransportBehaviour.TYPE);
					Flow other = next == null ? null : next.getFlow(side.getOpposite());
					if (other == null || !other.inbound && !other.complete)
						value -= 1e-6f;
				}
			}
			FluidRenderer.renderFluidStream(fluid, side, RADIUS, value, flow.inbound, buffer, ms, light);
		}
	}
}
