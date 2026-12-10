package com.mcremix.element;

import java.util.HashMap;
import java.util.Map;

import javax.annotation.Nullable;

import com.mcremix.McRemix;
import com.mcremix.lab.FlaskItem;

import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.event.TagsUpdatedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidType;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.tags.ITagManager;

/**
 * What is an element on its own (0.118.0), read from the element tags ({@link Element#itemTag},
 * {@link Element#fluidTag}) each time tags load, on the server and on the client: the items in each tag, every bucket
 * and filled flask of the fluids in it, and those fluids by name, as JEI writes them. The tooltips draw each one's Bohr
 * model from it; a pack or another mod adds an item to an element by adding it to the tag.
 */
@Mod.EventBusSubscriber(modid = McRemix.ID)
public final class Elements {
	private Elements() {}

	public record Index(Map<Item, Element> items, Map<FluidType, Element> fluids, Map<String, Element> names) {
		public static final Index EMPTY = new Index(Map.of(), Map.of(), Map.of());

		/** The element tags as they stand now. An item in two of them counts as the lighter element's. */
		public static Index fromTags() {
			Map<Item, Element> items = new HashMap<>();
			Map<FluidType, Element> fluids = new HashMap<>();
			Map<String, Element> names = new HashMap<>();
			ITagManager<Item> itemTags = ForgeRegistries.ITEMS.tags();
			ITagManager<Fluid> fluidTags = ForgeRegistries.FLUIDS.tags();
			for (Element element : PeriodicTable.all()) {
				if (itemTags != null)
					for (Item item : itemTags.getTag(element.itemTag()))
						items.putIfAbsent(item, element);
				if (fluidTags != null)
					for (Fluid fluid : fluidTags.getTag(element.fluidTag()))
						if (fluid != Fluids.EMPTY) {
							fluids.putIfAbsent(fluid.getFluidType(), element);
							names.putIfAbsent(fluid.getFluidType().getDescriptionId(), element);
						}
			}
			for (Item item : ForgeRegistries.ITEMS)
				if (item instanceof BucketItem bucket && fluids.containsKey(bucket.getFluid().getFluidType()))
					items.putIfAbsent(item, fluids.get(bucket.getFluid().getFluidType()));
			return new Index(Map.copyOf(items), Map.copyOf(fluids), Map.copyOf(names));
		}

		/** What element an item is, if it is one on its own; a flask is what it holds, as a bucket is. */
		@Nullable
		public Element of(ItemStack stack) {
			if (stack.isEmpty())
				return null;
			if (stack.getItem() instanceof FlaskItem) {
				FluidStack fluid = FlaskItem.contents(stack);
				return fluid.isEmpty() ? null : of(fluid.getFluid());
			}
			return items.get(stack.getItem());
		}

		@Nullable
		public Element of(Fluid fluid) {
			return fluids.get(fluid.getFluidType());
		}

		/** The element of the fluid with this name (its type's description id), for tooltips JEI draws for fluids. */
		@Nullable
		public Element ofName(String descriptionId) {
			return names.get(descriptionId);
		}
	}

	private static volatile Index index = Index.EMPTY;

	public static Index index() {
		return index;
	}

	@SubscribeEvent
	public static void onTagsUpdated(TagsUpdatedEvent event) {
		index = Index.fromTags();
	}
}
