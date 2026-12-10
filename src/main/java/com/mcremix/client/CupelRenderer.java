package com.mcremix.client;

import com.mcremix.cupel.CupelBlock;
import com.mcremix.cupel.CupelBlockEntity;
import com.mcremix.fluids.MoltenMetal;
import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.foundation.blockEntity.renderer.SafeBlockEntityRenderer;

import net.createmod.catnip.platform.ForgeCatnipServices;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraftforge.fluids.FluidStack;

/**
 * What a cupel holds, in the hollow its model has ({@link CupelBlock#HOLLOW}): molten lead, glowing, sinking as it soaks
 * away, and once it has gone the bead of silver it left, a little drop that grows with every nugget's worth, glowing
 * while the cupel is on the heat and for a moment after its flash, and plain bright metal once it cools.
 */
public class CupelRenderer extends SafeBlockEntityRenderer<CupelBlockEntity> {
	/** How far in from the bone ash the metal is drawn, in pixels. */
	private static final float INSET = .05f;

	public CupelRenderer(BlockEntityRendererProvider.Context context) {}

	@Override
	protected void renderSafe(CupelBlockEntity be, float partialTicks, PoseStack ms, MultiBufferSource buffer,
		int light, int overlay) {
		float[] h = CupelBlock.HOLLOW;
		int lead = be.lead();
		if (lead > 0) {
			// a skin of lead at the least, so the last of it still shows
			float top = h[1] + Math.max(.15f, (h[4] - h[1]) * Math.min(1, (float) lead / CupelBlockEntity.CAPACITY));
			box(MoltenMetal.LEAD.stack(lead), h[0] + INSET, h[1], h[2] + INSET, h[3] - INSET, top, h[5] - INSET,
				LightTexture.FULL_BRIGHT, ms, buffer);
			return;
		}
		int bead = be.bead();
		if (bead <= 0)
			return;
		// a drop a pixel and a half across for a nugget's worth, growing to four
		float side = Math.min(4, 1.25f + .25f * bead), half = side / 2, mid = (h[0] + h[3]) / 2;
		box(MoltenMetal.SILVER.stack(MoltenMetal.NUGGET), mid - half, h[1], mid - half, mid + half,
			h[1] + side * .6f, mid + half, be.beadGlowing() ? LightTexture.FULL_BRIGHT : light, ms, buffer);
	}

	/** A box of metal between two corners in pixels. */
	private static void box(FluidStack fluid, float x0, float y0, float z0, float x1, float y1, float z1, int light,
		PoseStack ms, MultiBufferSource buffer) {
		float k = 1 / 16f;
		ForgeCatnipServices.FLUID_RENDERER.renderFluidBox(fluid, x0 * k, y0 * k, z0 * k, x1 * k, y1 * k, z1 * k,
			buffer, ms, light, false, true);
	}
}
