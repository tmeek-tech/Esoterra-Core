package com.mcremix.client;

import java.util.IdentityHashMap;
import java.util.Map;

import org.joml.Matrix4f;

import com.mcremix.McRemix;
import com.mcremix.element.BohrModel;
import com.mcremix.element.Element;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Component;

/**
 * Draws an element's Bohr model on its tooltip (Taran, 0.118.0), in place of the lone symbol elements showed since
 * 0.26.0, as {@link BohrModel} lays it out: the rings and nuclei as rows of pixels, the electrons as dots where the
 * clock puts them, then the symbols and the caption in the font.
 */
public class BohrTooltipRenderer implements ClientTooltipComponent {
	/** Each element's drawing, laid out once, until resources (and with them the language) reload or the font changes. */
	private static final Map<Element, Drawing> DRAWINGS = new IdentityHashMap<>();

	private final Drawing drawing;

	public BohrTooltipRenderer(Element element) {
		Font font = Minecraft.getInstance().font;
		Drawing cached = DRAWINGS.get(element);
		// laid out again when the font's widths change under it, as they do with the Unicode font
		if (cached == null || !cached.fits(font))
			DRAWINGS.put(element, cached = Drawing.of(font, element));
		drawing = cached;
	}

	public static void forget() {
		DRAWINGS.clear();
	}

	@Override
	public int getHeight() {
		return drawing.model.height + 2;
	}

	@Override
	public int getWidth(Font font) {
		return drawing.model.width;
	}

	@Override
	public void renderImage(Font font, int x, int y, GuiGraphics graphics) {
		BohrModel model = drawing.model;
		PoseStack pose = graphics.pose();
		pose.pushPose();
		pose.translate(x, y, 0);
		Matrix4f matrix = pose.last().pose();
		VertexConsumer buffer = graphics.bufferSource().getBuffer(RenderType.gui());
		for (int[] span : model.spans)
			quad(buffer, matrix, span[0], span[1], span[2], 1, span[3]);
		for (int[] at : model.electronsAt(BohrModel.seconds(Util.getMillis())))
			electron(buffer, matrix, at[0], at[1], at[2]);
		graphics.flush();
		for (int[] at : model.symbols)
			graphics.drawString(font, drawing.symbol, at[0], at[1], 0xFFFFFFFF, false);
		graphics.drawString(font, drawing.caption, model.captionX, model.captionY, 0xFFFFFFFF, false);
		pose.popPose();
	}

	/** A rectangle of whole pixels, wound as GuiGraphics.fill winds them so the GUI does not cull it. */
	private static void quad(VertexConsumer buffer, Matrix4f matrix, int x, int y, int w, int h, int colour) {
		int a = colour >>> 24, r = colour >> 16 & 0xFF, g = colour >> 8 & 0xFF, b = colour & 0xFF;
		buffer.vertex(matrix, x, y, 0).color(r, g, b, a).endVertex();
		buffer.vertex(matrix, x, y + h, 0).color(r, g, b, a).endVertex();
		buffer.vertex(matrix, x + w, y + h, 0).color(r, g, b, a).endVertex();
		buffer.vertex(matrix, x + w, y, 0).color(r, g, b, a).endVertex();
	}

	private static void electron(VertexConsumer buffer, Matrix4f matrix, int x, int y, int colour) {
		for (int[] p : BohrModel.dot(x, y))
			quad(buffer, matrix, p[0], p[1], 1, 1, p[2] << 24 | colour & 0xFFFFFF);
	}

	/** The model laid out for this font, with the text it writes. */
	private record Drawing(BohrModel model, Component symbol, Component caption) {
		static Drawing of(Font font, Element element) {
			Component symbol = Component.literal(element.symbol())
				.withStyle(style -> style.withColor(element.colour() & 0xFFFFFF));
			Component caption = Component.translatable("tooltip." + McRemix.ID + ".element",
				element.displayName().copy().withStyle(style -> style.withColor(element.colour() & 0xFFFFFF)),
				Component.literal(String.valueOf(element.number())))
				.withStyle(style -> style.withColor(BohrModel.GREY & 0xFFFFFF));
			return new Drawing(new BohrModel(element, font.width(symbol) - 1, font.width(caption) - 1), symbol, caption);
		}

		boolean fits(Font font) {
			return font.width(symbol) - 1 == model.symbolWidth && font.width(caption) - 1 == model.captionWidth;
		}
	}
}
