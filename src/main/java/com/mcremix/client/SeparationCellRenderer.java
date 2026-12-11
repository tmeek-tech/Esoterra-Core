package com.mcremix.client;

import com.mcremix.fluids.Chemical;
import com.mcremix.rareearths.SeparationCellBlock;
import com.mcremix.rareearths.SeparationCellBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.foundation.blockEntity.renderer.SafeBlockEntityRenderer;

import net.createmod.catnip.platform.ForgeCatnipServices;
import net.createmod.catnip.render.FluidRenderHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.extensions.common.IClientFluidTypeExtensions;
import net.minecraftforge.fluids.FluidStack;

/**
 * What a separation cell holds, drawn in its trough: the liquor below, the band of it the cell holds while the bank
 * parts it or else what its outlet has gathered, and the solvent floating on top, as thick as the cell is full of it.
 * Over a liquor the solvent is drawn as clear as the kerosene it mostly is, so the band shows through it, each
 * element's colour in its own stretch of the row; over the bare floor it is drawn as it pours.
 */
public class SeparationCellRenderer extends SafeBlockEntityRenderer<SeparationCellBlockEntity> {
	private static final float FLOOR = 2 / 16f;
	/**
	 * The liquor's layer, a band's whole height or an outlet's when full. With a full layer of solvent over it the cell
	 * is brimful to the top of its weirs, 12 pixels up, so a running bank's surface runs level from cell to cell with
	 * the weirs' steel between: any higher and it stood over a weir with a notch where the weir is.
	 */
	private static final float LIQUOR = 4 / 16f;
	/** The solvent's layer when the cell is full of it. */
	private static final float SOLVENT = 6 / 16f;
	/** How much the solvent over a liquor hides of it, out of 255. */
	private static final int SEE_THROUGH = 0x60;

	public SeparationCellRenderer(BlockEntityRendererProvider.Context context) {}

	@Override
	protected void renderSafe(SeparationCellBlockEntity be, float partialTicks, PoseStack ms, MultiBufferSource buffer,
		int light, int overlay) {
		BlockState state = be.getBlockState();
		if (!state.hasProperty(SeparationCellBlock.AXIS))
			return;
		boolean alongX = state.getValue(SeparationCellBlock.AXIS) == Direction.Axis.X;
		// along the axis the liquor reaches the weir at a joined end, the end wall at a closed one
		float a0 = state.getValue(SeparationCellBlock.NEGATIVE) ? 1 / 16f : 2 / 16f;
		float a1 = state.getValue(SeparationCellBlock.POSITIVE) ? 15 / 16f : 14 / 16f;
		float b0 = 2 / 16f, b1 = 14 / 16f;
		float x0 = alongX ? a0 : b0, x1 = alongX ? a1 : b1, z0 = alongX ? b0 : a0, z1 = alongX ? b1 : a1;

		float top = FLOOR;
		FluidStack liquor = be.band();
		float depth = LIQUOR;
		if (liquor.isEmpty()) {
			liquor = be.outletFluid();
			depth = LIQUOR * Math.min(1, liquor.getAmount() / (float) SeparationCellBlockEntity.OUTLET);
		}
		if (!liquor.isEmpty() && depth > 0) {
			ForgeCatnipServices.FLUID_RENDERER.renderFluidBox(liquor, x0, top, z0, x1, top + depth, z1, buffer, ms,
				light, false, true);
			top += depth;
		}
		int solvent = be.solvent();
		if (solvent <= 0)
			return;
		float thick = SOLVENT * solvent / SeparationCellBlockEntity.SOLVENT;
		FluidStack extractant = Chemical.EXTRACTANT.stack(solvent);
		if (top == FLOOR) {
			ForgeCatnipServices.FLUID_RENDERER.renderFluidBox(extractant, x0, top, z0, x1, top + thick, z1, buffer, ms,
				light, true, true);
			return;
		}
		IClientFluidTypeExtensions look = IClientFluidTypeExtensions.of(extractant.getFluid());
		TextureAtlasSprite sprite = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS)
			.apply(look.getStillTexture(extractant));
		int colour = look.getTintColor(extractant) & 0xFFFFFF | SEE_THROUGH << 24;
		FluidRenderHelper.renderStillTiledFace(Direction.UP, x0, z0, x1, z1, top + thick,
			FluidRenderHelper.getFluidBuilder(buffer), ms, light, colour, sprite);
	}
}
