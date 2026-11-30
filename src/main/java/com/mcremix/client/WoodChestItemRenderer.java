package com.mcremix.client;

import java.util.HashMap;
import java.util.Map;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.TrappedChestBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.TrappedChestBlockEntity;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

/**
 * A wood's chest or trapped chest in the hand, in slots and on the ground, drawn as vanilla draws its own: the chest's
 * block entity, standing nowhere, through the chest renderer, which takes its wood's textures (ChestRendererMixin).
 */
public class WoodChestItemRenderer extends BlockEntityWithoutLevelRenderer {
	public static final IClientItemExtensions EXTENSIONS = new IClientItemExtensions() {
		@Override
		public BlockEntityWithoutLevelRenderer getCustomRenderer() {
			return instance();
		}
	};

	private static WoodChestItemRenderer instance;

	/** One chest of each kind to draw, as vanilla keeps one of its own. */
	private final Map<Block, ChestBlockEntity> chests = new HashMap<>();

	private WoodChestItemRenderer() {
		super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
	}

	private static WoodChestItemRenderer instance() {
		if (instance == null)
			instance = new WoodChestItemRenderer();
		return instance;
	}

	@Override
	public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack poseStack,
		MultiBufferSource buffer, int light, int overlay) {
		if (!(stack.getItem() instanceof BlockItem item))
			return;
		ChestBlockEntity chest = chests.computeIfAbsent(item.getBlock(), block -> block instanceof TrappedChestBlock
			? new TrappedChestBlockEntity(BlockPos.ZERO, block.defaultBlockState())
			: new ChestBlockEntity(BlockPos.ZERO, block.defaultBlockState()));
		Minecraft.getInstance().getBlockEntityRenderDispatcher().renderItem(chest, poseStack, buffer, light, overlay);
	}
}
