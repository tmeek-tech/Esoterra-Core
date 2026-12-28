package com.mcremix.client;

import com.mcremix.ores.ElementCaves;
import com.simibubi.create.foundation.item.ItemDescription;
import com.simibubi.create.foundation.item.TooltipModifier;

import net.createmod.catnip.lang.FontHelper;
import net.minecraft.world.item.Item;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Tooltips, in Create's style, for the blocks of Esoterra: Depths' caves of single elements ({@link ElementCaves}): what
 * each of them is and what this mod makes of it. That mod can be played without Create, so it has none itself; the words
 * are in this mod's language file, under those blocks' names (tools/gen_element_caves.py). A block with none there gets no
 * tooltip.
 */
final class CaveTooltips {
	private CaveTooltips() {}

	static void register() {
		if (!ElementCaves.there())
			return;
		ForgeRegistries.ITEMS.getEntries().forEach(entry -> {
			Item item = entry.getValue();
			if (entry.getKey().location().getNamespace().equals(ElementCaves.DEPTHS)
				&& TooltipModifier.REGISTRY.get(item) == null)
				TooltipModifier.REGISTRY.register(item,
					new ItemDescription.Modifier(item, FontHelper.Palette.STANDARD_CREATE));
		});
	}
}
