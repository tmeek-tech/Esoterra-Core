package com.mcremix.pile;

import java.util.List;

import javax.annotation.Nullable;

import com.mcremix.radiation.Radioactivity;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * A target (0.132.0, card 111's pick): something sealed in an aluminium can to be pushed through a fuel channel in
 * place of a slug, so the pile's neutrons turn it into something else ({@link IrradiatingRecipe}). Taken out before it
 * is done it keeps how far it had got ({@code Irradiated}, 0 to 1), shown as a bar, and is a little radioactive for it.
 */
public class TargetItem extends Item implements Radioactivity.Varies {
	public static final String IRRADIATED = "Irradiated";

	/** What a target about to be done gives, beyond a fresh one: what the neutrons have made in it so far. */
	private final double done;

	public TargetItem(Properties properties, double done) {
		super(properties);
		this.done = done;
	}

	/** How far a target has been irradiated, 0 to 1. */
	public static double irradiated(ItemStack stack) {
		CompoundTag tag = stack.getTag();
		return tag == null ? 0 : Mth.clamp(tag.getDouble(IRRADIATED), 0, 1);
	}

	/** A copy of {@code stack}, one target, irradiated {@code share} of the way. */
	public static ItemStack withIrradiated(ItemStack stack, double share) {
		ItemStack out = stack.copyWithCount(1);
		if (share <= 1e-6)
			out.removeTagKey(IRRADIATED);
		else
			out.getOrCreateTag().putDouble(IRRADIATED, Math.min(1, share));
		return out;
	}

	@Override
	public double radioactivity(ItemStack stack) {
		return irradiated(stack) * done;
	}

	@Override
	public boolean isBarVisible(ItemStack stack) {
		return irradiated(stack) > 0;
	}

	@Override
	public int getBarWidth(ItemStack stack) {
		return Math.round(13 * (float) irradiated(stack));
	}

	@Override
	public int getBarColor(ItemStack stack) {
		return 0x7FD4FF;
	}

	@Override
	public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
		double share = irradiated(stack);
		if (share > 0)
			tooltip.add(Component.translatable("item.esoterra_core.target.irradiated", Math.max(1, Math.round(100 * share)))
				.withStyle(ChatFormatting.GRAY));
	}
}
