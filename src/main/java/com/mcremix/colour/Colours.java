package com.mcremix.colour;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Function;

import com.mcremix.mixin.DispenserBlockAccessor;
import com.mcremix.mixin.FireBlockAccessor;
import com.mcremix.mixin.SheepAccessor;
import com.simibubi.create.foundation.utility.DyeHelper;

import net.minecraft.core.cauldron.CauldronInteraction;
import net.minecraft.core.dispenser.DispenseItemBehavior;
import net.minecraft.core.dispenser.ShulkerBoxDispenseBehavior;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.registries.ForgeRegistries;

/** The new colours' hooks into vanilla and Create that are not blocks of their own, and their place in the creative tabs. */
public class Colours {

	/**
	 * On the common setup's main-thread work. Vanilla gives these to its sixteen colours' things one by one, so the new
	 * colours' are given the same. (Beds as villagers' homes: PoiTypesMixin.)
	 */
	public static void setup() {
		FireBlockAccessor fire = (FireBlockAccessor) Blocks.FIRE;
		// what a dispenser does with a carpet: puts it on a llama in front of it
		DispenseItemBehavior carpet = ((DispenserBlockAccessor) Blocks.DISPENSER)
			.esoterra_core$getDispenseMethod(new ItemStack(Items.PURPLE_CARPET));
		for (ColourBlocks.ColourSet set : ColourBlocks.SETS.values()) {
			NewColour c = set.colour;
			// wool and carpets burn as vanilla's do
			fire.esoterra_core$setFlammable(set.wool.get(), 30, 60);
			fire.esoterra_core$setFlammable(set.carpet.get(), 60, 20);
			// the wool a sheep of the colour is sheared for
			SheepAccessor.esoterra_core$woolByColour().put(c.dye(), set.wool.get());
			// Create's colours for it (nixie tubes, sails): a light and a dark
			DyeHelper.addDye(c.dye(), c.diffuse, darker(c.diffuse), () -> set.wool.get());
			// dispensers place shulker boxes, as vanilla's (see ShulkerBoxBlockMixin), and put carpets on llamas
			DispenserBlock.registerBehavior(set.shulkerBox.get(), new ShulkerBoxDispenseBehavior());
			DispenserBlock.registerBehavior(set.carpet.get(), carpet);
			// a water cauldron washes a banner's last pattern off, and a shulker box's colour
			CauldronInteraction.WATER.put(set.banner.get().asItem(), CauldronInteraction.BANNER);
			CauldronInteraction.WATER.put(set.shulkerBox.get().asItem(), CauldronInteraction.SHULKER_BOX);
		}
	}

	private static int darker(int rgb) {
		int r = (rgb >> 16) & 255, g = (rgb >> 8) & 255, b = rgb & 255;
		return ((r * 11 / 20) << 16) | ((g * 11 / 20) << 8) | (b * 11 / 20);
	}

	/**
	 * Every colour, vanilla's and this mod's, in the order the creative tabs list them: vanilla's own order, from white
	 * round to pink, with each new colour beside the one it is nearest.
	 */
	public static final List<String> TAB_ORDER = List.of("white", "light_gray", "gray", "black", "brown", "tan", "ochre",
		"sienna", "red", "maroon", "orange", "coral", "yellow", "lime", "sage", "green", "forest_green", "malachite_green",
		"mint", "cyan", "teal", "aqua", "light_blue", "periwinkle", "blue", "indigo", "purple", "plum", "lilac", "magenta",
		"orchid", "pink");

	/**
	 * The new colours' things go only in vanilla's creative tabs, among vanilla's own colours (Taran, 2026-11-30: in the
	 * Colored Blocks tab, not this mod's): blocks in Colored Blocks, beds, banners, candles and shulker boxes in
	 * Functional Blocks as well, as vanilla's are, and dyes in Ingredients. {@link #isColourItem} keeps them out of this
	 * mod's tab.
	 */
	public static void fillTabs(BuildCreativeModeTabContentsEvent event) {
		var tab = event.getTabKey();
		if (tab == CreativeModeTabs.COLORED_BLOCKS) {
			place(event, "wool", s -> s.wool.get());
			place(event, "carpet", s -> s.carpet.get());
			place(event, "terracotta", s -> s.terracotta.get());
			place(event, "concrete", s -> s.concrete.get());
			place(event, "concrete_powder", s -> s.concretePowder.get());
			place(event, "glazed_terracotta", s -> s.glazedTerracotta.get());
			place(event, "stained_glass", s -> s.stainedGlass.get());
			place(event, "stained_glass_pane", s -> s.stainedGlassPane.get());
			place(event, "shulker_box", s -> s.shulkerBox.get());
			place(event, "bed", s -> s.bed.get());
			place(event, "candle", s -> s.candle.get());
			place(event, "banner", s -> s.banner.get());
		} else if (tab == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
			place(event, "shulker_box", s -> s.shulkerBox.get());
			place(event, "bed", s -> s.bed.get());
			place(event, "candle", s -> s.candle.get());
			place(event, "banner", s -> s.banner.get());
		} else if (tab == CreativeModeTabs.INGREDIENTS) {
			place(event, "dye", s -> s.dye.get());
		}
	}

	/**
	 * Puts each new colour's thing of a kind after the colour before it in {@link #TAB_ORDER}, where the tab has
	 * vanilla's things of that kind (if another mod took one out, ours follow the one before it).
	 */
	private static void place(BuildCreativeModeTabContentsEvent event, String kind,
		Function<ColourBlocks.ColourSet, ItemLike> item) {
		ItemStack previous = null;
		for (String colour : TAB_ORDER) {
			DyeColor dye = DyeColor.byName(colour, null);
			NewColour c = dye == null ? null : NewColour.of(dye);
			if (c == null) {
				Item vanilla = ForgeRegistries.ITEMS.getValue(new ResourceLocation("minecraft", colour + "_" + kind));
				ItemStack stack = vanilla == null ? ItemStack.EMPTY : new ItemStack(vanilla);
				if (!stack.isEmpty() && event.getEntries().contains(stack))
					previous = stack;
			} else if (previous != null) {
				ItemStack stack = new ItemStack(item.apply(ColourBlocks.of(c)));
				event.getEntries().putAfter(previous, stack, CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS);
				previous = stack;
			}
		}
	}

	private static Set<Item> colourItems;

	/** Whether an item is one of the new colours' (a dye, wool, a bed...), which this mod's own tab leaves out. */
	public static boolean isColourItem(Item item) {
		if (colourItems == null) {
			Set<Item> all = new HashSet<>();
			for (ColourBlocks.ColourSet set : ColourBlocks.SETS.values())
				for (ItemLike thing : set.items())
					all.add(thing.asItem());
			colourItems = all;
		}
		return colourItems.contains(item);
	}
}
