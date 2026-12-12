package com.mcremix.client;

import com.mcremix.accelerator.AtomTrapBlock;
import com.mcremix.accelerator.AtomTraps;
import com.mcremix.element.Element;
import com.mcremix.registry.ModAccelerator;
import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.minecraftforge.client.model.data.ModelData;

/**
 * A filled Atom Trap in slots, the hand and on the ground (card 139's pick): its block, with its atom moving inside, as
 * set down. Its item model is a built-in one carrying the block's display angles.
 */
public class AtomTrapItemRenderer extends BlockEntityWithoutLevelRenderer {
	public static final IClientItemExtensions EXTENSIONS = new IClientItemExtensions() {
		@Override
		public BlockEntityWithoutLevelRenderer getCustomRenderer() {
			return instance();
		}
	};

	private static AtomTrapItemRenderer instance;

	private AtomTrapItemRenderer() {
		super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
	}

	private static AtomTrapItemRenderer instance() {
		if (instance == null)
			instance = new AtomTrapItemRenderer();
		return instance;
	}

	@Override
	public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack ms, MultiBufferSource buffer,
		int light, int overlay) {
		BlockState state = ModAccelerator.ATOM_TRAP.getDefaultState().setValue(AtomTrapBlock.FILLED, true);
		Minecraft.getInstance().getBlockRenderer().renderSingleBlock(state, ms, buffer, light, overlay,
			ModelData.EMPTY, null);
		Element element = AtomTraps.element(stack);
		if (element != null)
			AtomGlow.draw(ms, buffer, element.colour(), Util.getMillis() / 1000.0, AtomTrapRenderer.CX,
				AtomTrapRenderer.CY, AtomTrapRenderer.CZ);
	}
}
