package com.mcremix.mixin;

import java.util.List;
import java.util.function.Function;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.mcremix.client.OwnParts;

import net.minecraft.client.renderer.block.model.multipart.MultiPart;
import net.minecraft.client.renderer.block.model.multipart.Selector;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.Material;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ModelState;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;

/** Each state of this mod's machines keeps only the parts of the model that it shows ({@link OwnParts}). */
@Mixin(MultiPart.class)
public abstract class MultiPartMixin {
	@Shadow
	@Final
	private StateDefinition<Block, BlockState> definition;
	@Shadow
	@Final
	private List<Selector> selectors;

	@Unique
	private OwnParts esoterra_core$own;
	@Unique
	private boolean esoterra_core$asked;

	@Inject(method = "bake", at = @At("HEAD"), cancellable = true)
	private void esoterra_core$onlyWhatShows(ModelBaker baker, Function<Material, TextureAtlasSprite> sprites, ModelState turned,
		ResourceLocation location, CallbackInfoReturnable<BakedModel> cir) {
		if (!esoterra_core$asked) {
			esoterra_core$own = OwnParts.of(definition, selectors);
			esoterra_core$asked = true;
		}
		BakedModel model = esoterra_core$own == null ? null : esoterra_core$own.bake(baker, sprites, turned, location);
		if (model != null)
			cir.setReturnValue(model);
	}
}
