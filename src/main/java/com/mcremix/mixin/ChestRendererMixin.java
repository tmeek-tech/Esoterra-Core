package com.mcremix.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.mcremix.client.WoodChestMaterials;
import com.mcremix.wood.WoodenChest;

import net.minecraft.client.renderer.blockentity.ChestRenderer;
import net.minecraft.client.resources.model.Material;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.properties.ChestType;

/**
 * A wood's chest is vanilla's chest block entity, drawn by vanilla's renderer in its own wood's textures. At Christmas
 * it turns into a present as vanilla's do. {@code getMaterial} is Forge's, so it keeps its name in a built jar.
 */
@Mixin(ChestRenderer.class)
public abstract class ChestRendererMixin {
	@Shadow
	private boolean xmasTextures;

	@Inject(method = "getMaterial", at = @At("HEAD"), cancellable = true, remap = false)
	private void esoterra_core$woodChests(BlockEntity blockEntity, ChestType type, CallbackInfoReturnable<Material> cir) {
		if (!xmasTextures && blockEntity.getBlockState().getBlock() instanceof WoodenChest chest)
			cir.setReturnValue(WoodChestMaterials.of(chest, type));
	}
}
