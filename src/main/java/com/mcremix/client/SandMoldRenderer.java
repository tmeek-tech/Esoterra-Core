package com.mcremix.client;

import com.mcremix.crucible.SandMoldBlock;
import com.mcremix.crucible.SandMoldBlockEntity;
import com.mcremix.fluids.MoltenMetal;
import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.foundation.blockEntity.renderer.SafeBlockEntityRenderer;

import dev.engine_room.flywheel.lib.transform.TransformStack;
import net.createmod.catnip.platform.ForgeCatnipServices;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraftforge.fluids.FluidStack;

/**
 * The metal in a sand mold set down, molten and glowing: up its hollow as it fills, and, while it pours in, a skin of it
 * running along the runner the stream comes in by (and the runner full, once the metal is up to it). The hollow and
 * runner are where {@link SandMoldBlock} says its model has them.
 */
public class SandMoldRenderer extends SafeBlockEntityRenderer<SandMoldBlockEntity> {
	/** How thick the metal running along the runner is, and how far in from the sand the metal is drawn, in pixels. */
	private static final float SKIN = .5f, INSET = .05f;

	public SandMoldRenderer(BlockEntityRendererProvider.Context context) {}

	@Override
	protected void renderSafe(SandMoldBlockEntity be, float partialTicks, PoseStack ms, MultiBufferSource buffer,
		int light, int overlay) {
		MoltenMetal metal = be.metal();
		int amount = be.amount();
		if (metal == null || amount <= 0 || !(be.getBlockState().getBlock() instanceof SandMoldBlock block))
			return;
		FluidStack fluid = metal.stack(amount);
		float[] h = block.hollow, r = block.runner;
		float top = h[1] + (h[4] - h[1]) * Math.min(1, (float) amount / be.capacity());
		float runnerTop = Math.min(r[4], Math.max(top, be.pouredInto() ? r[1] + SKIN : 0));

		ms.pushPose();
		// the model faces north; the blockstate turns it as vanilla turns a model y degrees
		Direction facing = be.getBlockState().getValue(SandMoldBlock.FACING);
		TransformStack.of(ms).center().rotateYDegrees(-((facing.toYRot() + 180) % 360)).uncenter();
		box(fluid, h[0], h[1], h[2], h[3], top, h[5], ms, buffer);
		if (runnerTop > r[1])
			box(fluid, r[0], r[1], r[2], r[3], runnerTop, h[2], ms, buffer);
		ms.popPose();
	}

	/** A box of metal between two corners in pixels, drawn a hair inside the sand round it. */
	private static void box(FluidStack fluid, float x0, float y0, float z0, float x1, float y1, float z1, PoseStack ms,
		MultiBufferSource buffer) {
		float k = 1 / 16f;
		ForgeCatnipServices.FLUID_RENDERER.renderFluidBox(fluid, (x0 + INSET) * k, y0 * k, (z0 + INSET) * k,
			(x1 - INSET) * k, y1 * k, (z1 - INSET) * k, buffer, ms, LightTexture.FULL_BRIGHT, false, true);
	}
}
