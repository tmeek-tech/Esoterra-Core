package com.mcremix.client.uv;

import com.mcremix.McRemix;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;

import net.minecraft.client.renderer.RenderType;

/**
 * Light laid over blocks already drawn (0.158.0): the block textures added to what is there, brighter or fainter by each
 * corner's alpha, just in front of the faces they lie on, and fading into fog as a spider's eyes do.
 */
final class UvRenderTypes extends RenderType {
	static final RenderType LIGHT = create(McRemix.ID + ":uv_light", DefaultVertexFormat.NEW_ENTITY,
		VertexFormat.Mode.QUADS, 1 << 16, false, false, CompositeState.builder()
			.setShaderState(RENDERTYPE_EYES_SHADER)
			.setTextureState(BLOCK_SHEET_MIPPED)
			.setTransparencyState(LIGHTNING_TRANSPARENCY)
			.setCullState(CULL)
			.setLayeringState(POLYGON_OFFSET_LAYERING)
			.setWriteMaskState(COLOR_WRITE)
			.createCompositeState(false));

	private UvRenderTypes(String name, VertexFormat format, VertexFormat.Mode mode, int size, boolean crumbling,
		boolean sorted, Runnable setup, Runnable clear) {
		super(name, format, mode, size, crumbling, sorted, setup, clear);
	}
}
