package com.mcremix.polonium;

import java.util.List;
import java.util.Locale;

import javax.annotation.Nullable;

import com.mcremix.heat.HeatLevel;
import com.mcremix.radiation.Radioactivity;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

/**
 * A polonium heater picked up keeps its polonium (card 127), which goes on fading in the pocket as anywhere else: its
 * tooltip says what it holds now and how hot that keeps it, and it gives off a hundredth of its beads' worth.
 */
public class PoloniumHeaterItem extends BlockItem implements Radioactivity.Varies {
	public PoloniumHeaterItem(Block block, Properties properties) {
		super(block, properties);
	}

	@Override
	public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
		super.appendHoverText(stack, level, tooltip, flag);
		if (stack.getTagElement("BlockEntityTag") == null)
			return;
		double worth = PoloniumHeaterBlockEntity.worthOf(stack, level == null ? 0 : level.getGameTime());
		if (worth <= 0.005)
			return;
		HeatLevel heat = PoloniumHeaterBlockEntity.heatOf(worth);
		tooltip.add(Component.translatable("esoterra_core.polonium_heater.holds", String.format(Locale.ROOT, "%.2f", worth))
			.withStyle(ChatFormatting.GRAY).append(Component.literal(" ")).append(heat.displayName()));
	}

	/** Its polonium as fed, without its fading since: the item has no clock to read. */
	@Override
	public double radioactivity(ItemStack stack) {
		CompoundTag tag = stack.getTagElement("BlockEntityTag");
		double worth = tag == null ? 0 : Math.max(0, tag.getDouble("Worth"));
		return worth * PoloniumHeaterBlockEntity.beadActivity() * PoloniumHeaterBlockEntity.CASING;
	}
}
