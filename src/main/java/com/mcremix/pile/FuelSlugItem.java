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
 * A fuel slug (0.132.0, card 103's pick): a short rod of natural uranium sealed in a can, pushed through a fuel channel
 * of a graphite pile. Its can is its limit: aluminium, the first cans, fails once the slug is hotter than 400 C, the
 * zirconium of later fuel holds to 1,200 C. Taken out part-burnt, it keeps how far it had burnt ({@code Burnup}, 0 to
 * 1), shown as a bar, and is the more radioactive for the fission products in it; once it has made
 * {@link PileModel#SLUG_ENERGY} it is spent, and the channel turns it into a spent slug.
 */
public class FuelSlugItem extends Item implements Radioactivity.Varies {
	public static final String BURNUP = "Burnup";
	/** What a slug about to be spent gives, beyond a fresh one: the fission products built up in it. */
	public static final double SPENT_ACTIVITY = 6.0;

	/** Its can, and the slug temperature it fails at, C. */
	public enum Can {
		ALUMINIUM(400), ZIRCONIUM(1200);

		public final double fails;

		Can(double fails) {
			this.fails = fails;
		}
	}

	private final Can can;

	public FuelSlugItem(Properties properties, Can can) {
		super(properties);
		this.can = can;
	}

	public Can can() {
		return can;
	}

	/** How far a slug has burnt, 0 to 1. */
	public static double burnup(ItemStack stack) {
		CompoundTag tag = stack.getTag();
		return tag == null ? 0 : Mth.clamp(tag.getDouble(BURNUP), 0, 1);
	}

	/** A copy of {@code stack}, one slug, burnt {@code burnup} of the way; a fresh one has no tag, and stacks. */
	public static ItemStack withBurnup(ItemStack stack, double burnup) {
		ItemStack out = stack.copyWithCount(1);
		if (burnup <= 1e-6)
			out.removeTagKey(BURNUP);
		else
			out.getOrCreateTag().putDouble(BURNUP, Math.min(1, burnup));
		return out;
	}

	@Override
	public double radioactivity(ItemStack stack) {
		return burnup(stack) * SPENT_ACTIVITY;
	}

	@Override
	public boolean isBarVisible(ItemStack stack) {
		return burnup(stack) > 0;
	}

	@Override
	public int getBarWidth(ItemStack stack) {
		return Math.round(13 * (float) (1 - burnup(stack)));
	}

	@Override
	public int getBarColor(ItemStack stack) {
		// green fresh, to amber nearly spent
		return Mth.hsvToRgb((float) (0.33 * (1 - burnup(stack))), 0.85f, 0.9f);
	}

	@Override
	public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
		double burnup = burnup(stack);
		if (burnup > 0)
			tooltip.add(Component.translatable("item.esoterra_core.fuel_slug.burnt", Math.max(1, Math.round(100 * burnup)))
				.withStyle(ChatFormatting.GRAY));
	}
}
