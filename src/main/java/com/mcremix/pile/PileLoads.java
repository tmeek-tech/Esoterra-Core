package com.mcremix.pile;

import javax.annotation.Nullable;

import com.mcremix.registry.ModPile;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * What a fuel channel takes (0.132.0): fuel slugs, spent and burnt ones on their way out, targets for the neutrons to
 * work on (card 111) and neutron sources to start a pile by (card 108). Nothing else fits a channel.
 */
public final class PileLoads {
	/** What a source gives, kW: radium-beryllium as card 108 has it, americium's and californium's more. */
	public static final double RADIUM_BERYLLIUM = 0.01, AMERICIUM_BERYLLIUM = 0.02, CALIFORNIUM = 0.05;
	/** What a spent or burnt slug takes of the neutrons, its fission products' share, as a rod block's worth. */
	public static final double SPENT_WORTH = 0.1;
	/** What a target takes of them. */
	public static final double TARGET_WORTH = 0.2;

	public enum Kind {
		NONE, SLUG, SPENT, TARGET, SOURCE;

		/** What a channel holding it looks like ({@link FuelChannelBlock#LOAD}). */
		public FuelChannelBlock.Load look() {
			return switch (this) {
				case NONE -> FuelChannelBlock.Load.EMPTY;
				case SLUG -> FuelChannelBlock.Load.SLUG;
				case SPENT -> FuelChannelBlock.Load.SPENT;
				case TARGET -> FuelChannelBlock.Load.TARGET;
				case SOURCE -> FuelChannelBlock.Load.SOURCE;
			};
		}
	}

	private PileLoads() {}

	public static Kind kind(@Nullable Level level, ItemStack stack) {
		if (stack.isEmpty())
			return Kind.NONE;
		Item item = stack.getItem();
		if (item instanceof FuelSlugItem)
			return Kind.SLUG;
		if (item == ModPile.SPENT_FUEL_SLUG.get() || item == ModPile.BURNT_FUEL_SLUG.get())
			return Kind.SPENT;
		if (source(stack) > 0)
			return Kind.SOURCE;
		if (IrradiatingRecipe.of(level, stack).isPresent() || IrradiatingRecipe.made(level, stack))
			return Kind.TARGET;
		return Kind.NONE;
	}

	/** Whether a channel takes {@code stack}. */
	public static boolean fits(@Nullable Level level, ItemStack stack) {
		return kind(level, stack) != Kind.NONE;
	}

	/** What a neutron source gives, kW, or 0 if {@code stack} is none. */
	public static double source(ItemStack stack) {
		if (stack.isEmpty())
			return 0;
		Item item = stack.getItem();
		if (item == ModPile.RADIUM_BERYLLIUM_SOURCE.get())
			return RADIUM_BERYLLIUM;
		if (item == ModPile.AMERICIUM_BERYLLIUM_SOURCE.get())
			return AMERICIUM_BERYLLIUM;
		if (item == ModPile.CALIFORNIUM_SOURCE.get())
			return CALIFORNIUM;
		return 0;
	}

	/**
	 * Whether {@code stack} is done in the pile: a spent or burnt slug, or a target the neutrons have done with. A full
	 * line takes another push only if something in it is (card 103's pick), so fresh slugs stay in.
	 */
	public static boolean finished(@Nullable Level level, ItemStack stack) {
		return switch (kind(level, stack)) {
			case SPENT -> true;
			case TARGET -> IrradiatingRecipe.of(level, stack).isEmpty();
			default -> false;
		};
	}
}
