package com.mcremix.client;

import com.mcremix.accelerator.AtomTrapBlock;
import com.mcremix.accelerator.AtomTrapBlockEntity;
import com.mcremix.element.Element;
import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.foundation.blockEntity.renderer.SafeBlockEntityRenderer;

import net.minecraft.Util;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;

/** Draws the atom in an Atom Trap set down, moving inside its glass cell ({@link AtomGlow}). */
public class AtomTrapRenderer extends SafeBlockEntityRenderer<AtomTrapBlockEntity> {
	/** The middle of the glass cell, in pixels: standing, and how much higher hanging. */
	public static final float CX = 8, CY = 6, CZ = 8, HANGING_RAISE = 3;

	public AtomTrapRenderer(BlockEntityRendererProvider.Context context) {}

	@Override
	protected void renderSafe(AtomTrapBlockEntity be, float partialTicks, PoseStack ms, MultiBufferSource buffer,
		int light, int overlay) {
		Element element = be.element();
		if (element == null)
			return;
		boolean hanging = be.getBlockState().hasProperty(AtomTrapBlock.HANGING)
			&& be.getBlockState().getValue(AtomTrapBlock.HANGING);
		// each trap's atom its own way along, so a shelf of them doesn't move in step
		double t = Util.getMillis() / 1000.0 + (be.getBlockPos().hashCode() & 1023) * 0.37;
		AtomGlow.draw(ms, buffer, element.colour(), t, CX, CY + (hanging ? HANGING_RAISE : 0), CZ);
	}
}
