package com.mcremix.lab;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import javax.annotation.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.minecraftforge.fluids.FluidStack;

/**
 * A piece of lab glass as an item. Picked up whole ({@link KeepsContents}), it holds what it held, in its block entity's
 * save under {@code BlockEntityTag}, which the game loads into the piece when it is set down again; its tooltip lists
 * it, it is drawn with it inside, and like a full bucket it no longer stacks. A cow receiver also keeps which of its
 * flasks was under the drip.
 */
public class LabGlassItem extends BlockItem {
	public static final String KEPT = "BlockEntityTag";

	public LabGlassItem(Block block, Properties properties) {
		super(block, properties);
	}

	/** What a piece picked up holds, in its block entity's save keys, or null if it was empty. */
	@Nullable
	public static CompoundTag kept(ItemStack stack) {
		return stack.getTagElement(KEPT);
	}

	/** Puts what a piece held, {@code kept}, in its item, with how it was turned if that matters to what it holds. */
	public static void keep(ItemStack stack, CompoundTag kept, BlockState state) {
		stack.addTagElement(KEPT, kept);
		if (state.hasProperty(CowReceiverBlock.TURN) && state.getValue(CowReceiverBlock.TURN) != 0)
			stack.getOrCreateTagElement("BlockStateTag").putString(CowReceiverBlock.TURN.getName(),
				String.valueOf(state.getValue(CowReceiverBlock.TURN)));
	}

	@Override
	public int getMaxStackSize(ItemStack stack) {
		return kept(stack) != null ? 1 : super.getMaxStackSize(stack);
	}

	@Override
	public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
		super.appendHoverText(stack, level, tooltip, flag);
		CompoundTag kept = kept(stack);
		if (kept != null)
			tooltip.addAll(describe(kept));
	}

	/**
	 * What a kept save holds, a line each: every liquid or gas with its amount, then every stack of items (a catalyst,
	 * what settled), in the order of the keys they are saved under, which puts what went in before what it made.
	 */
	public static List<Component> describe(CompoundTag kept) {
		List<Component> lines = new ArrayList<>();
		List<String> keys = new ArrayList<>(kept.getAllKeys());
		keys.sort(null);
		for (String key : keys)
			if (kept.get(key) instanceof CompoundTag tag && tag.contains("FluidName", Tag.TAG_STRING)) {
				FluidStack fluid = FluidStack.loadFluidStackFromNBT(tag);
				if (!fluid.isEmpty())
					lines.add(Component.translatable("esoterra_core.lab_glass.holds", fluid.getDisplayName(),
						fluid.getAmount()).withStyle(ChatFormatting.GRAY));
			}
		for (String key : keys)
			if (kept.get(key) instanceof CompoundTag tag && tag.contains("Items", Tag.TAG_LIST)) {
				ListTag items = tag.getList("Items", Tag.TAG_COMPOUND);
				for (int i = 0; i < items.size(); i++) {
					ItemStack item = ItemStack.of(items.getCompound(i));
					if (!item.isEmpty())
						lines.add(Component.translatable("esoterra_core.lab_glass.item", item.getHoverName(),
							item.getCount()).withStyle(ChatFormatting.GRAY));
				}
			}
		if (kept.contains("Batch", Tag.TAG_COMPOUND))
			lines.add(Component.translatable("esoterra_core.lab_glass.batch").withStyle(ChatFormatting.GOLD));
		return lines;
	}

	/** Drawn as its model with what it holds inside, as the piece is set down. */
	@Override
	@OnlyIn(Dist.CLIENT)
	public void initializeClient(Consumer<IClientItemExtensions> consumer) {
		consumer.accept(com.mcremix.client.LabGlassItemRenderer.extensions(this));
	}
}
