package com.mcremix.wood;

import java.util.function.Consumer;

import javax.annotation.Nullable;

import com.mcremix.kinetics.WoodSpecies;
import com.mcremix.mixin.AbstractChestedHorseInvoker;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.horse.AbstractChestedHorse;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

/**
 * A wood's chest, trapped chest, crafting table or barrel as an item: it burns as vanilla's does, 15 seconds, unless its
 * wood is crimson or warped, which never burn, and a chest fits a donkey, mule or llama as vanilla's does. A chest is
 * drawn in the hand as its block is (WoodChestItemRenderer): its item model is vanilla's chest's, a built-in one; a
 * crafting table's and a barrel's are their blocks', so the renderer is never asked for them.
 */
public class WoodBlockItem extends BlockItem {
	/** Vanilla's burn time for a chest, a trapped chest, a crafting table and a barrel. */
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

	/**
	 * A wood's chest (not a trapped one) fits a tame donkey, mule or llama that has none and no rider, as vanilla's does
	 * (AbstractChestedHorse.mobInteract, which knows only vanilla's, then asks the item). The animal keeps only that it
	 * has a chest, so it drops vanilla's.
	 */
	@Override
	public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target,
		InteractionHand hand) {
		if (fitsChestTo(target)) {
			((AbstractChestedHorseInvoker) target).esoterra_core$equipChest(player, stack);
			return InteractionResult.sidedSuccess(player.level().isClientSide);
		}
		return super.interactLivingEntity(stack, player, target, hand);
	}

	/** Whether this is a wood's chest and the animal one it fits from the hand, as vanilla's would. */
	private boolean fitsChestTo(LivingEntity target) {
		return getBlock() instanceof WoodenChest chest && !chest.trapped() && target instanceof AbstractChestedHorse horse
			&& horse.isAlive() && horse.isTamed() && !horse.hasChest() && !horse.isVehicle();
	}

	/** Called from Item's constructor, before this one has set anything, so it can't ask which block it is. */
	@Override
	@OnlyIn(Dist.CLIENT)
	public void initializeClient(Consumer<IClientItemExtensions> consumer) {
		consumer.accept(com.mcremix.client.WoodChestItemRenderer.EXTENSIONS);
	}
}
