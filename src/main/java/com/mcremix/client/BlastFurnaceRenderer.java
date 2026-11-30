package com.mcremix.client;

import com.mcremix.blastfurnace.BlastFurnaceBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.foundation.blockEntity.renderer.SafeBlockEntityRenderer;

import net.createmod.catnip.platform.ForgeCatnipServices;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.fluids.FluidStack;

/**
 * A blast furnace's taphole stream (0.53.0): the pig iron falls from the end of the runner to where the server says it
 * lands, as a crucible's stream does. The furnace itself is block models, its sections' middles drawing each layer.
 */
public class BlastFurnaceRenderer extends SafeBlockEntityRenderer<BlastFurnaceBlockEntity> {
	/** Half the stream's width, in blocks. */
	private static final float HALF = 1.5f / 16;

	public BlastFurnaceRenderer(BlockEntityRendererProvider.Context context) {}

	@Override
	protected void renderSafe(BlastFurnaceBlockEntity be, float partialTicks, PoseStack ms, MultiBufferSource buffer,
		int light, int overlay) {
		FluidStack tapping = be.tapping();
		if (tapping.isEmpty() || !be.isCore())
			return;
		Vec3 lip = be.lip().subtract(Vec3.atLowerCornerOf(be.getBlockPos()));
		float bottom = be.streamBottom() - be.getBlockPos().getY();
		if (bottom < lip.y)
			ForgeCatnipServices.FLUID_RENDERER.renderFluidBox(tapping, (float) lip.x - HALF, bottom, (float) lip.z - HALF,
				(float) lip.x + HALF, (float) lip.y, (float) lip.z + HALF, buffer, ms, LightTexture.FULL_BRIGHT, true,
				true);
	}

	@Override
	public boolean shouldRenderOffScreen(BlastFurnaceBlockEntity be) {
		return true;
	}
}
