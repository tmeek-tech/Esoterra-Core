package com.mcremix.wood;

import java.util.function.Consumer;

import javax.annotation.Nullable;

import com.mcremix.kinetics.WoodSpecies;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

/**
 * A wood's chest, trapped chest or crafting table as an item: it burns as vanilla's does, 15 seconds, unless its wood is
 * crimson or warped, which never burn. A chest is drawn in the hand as its block is (WoodChestItemRenderer): its item
 * model is vanilla's chest's, a built-in one; a crafting table's is its block's, so the renderer is never asked for it.
 */
public class WoodBlockItem extends BlockItem {
	/** Vanilla's burn time for a chest, a trapped chest and a crafting table. */
	public static final int BURN_TIME = 300;

	private final WoodSpecies wood;

	public WoodBlockItem(Block block, Properties properties, WoodSpecies wood) {
		super(block, properties);
		this.wood = wood;
	}

	@Override
	public int getBurnTime(ItemStack stack, @Nullable RecipeType<?> recipeType) {
		return wood.fireproof ? 0 : BURN_TIME;
	}

	/** Called from Item's constructor, before this one has set anything, so it can't ask which block it is. */
	@Override
	@OnlyIn(Dist.CLIENT)
	public void initializeClient(Consumer<IClientItemExtensions> consumer) {
		consumer.accept(com.mcremix.client.WoodChestItemRenderer.EXTENSIONS);
	}
}
