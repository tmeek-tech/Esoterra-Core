package com.mcremix.radiation;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mcremix.McRemix;

import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.tags.TagKey;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.event.TagsUpdatedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidUtil;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * How radioactive each thing is (0.131.0, the element goal's ninth stage): the dose a second it gives at a block away,
 * for one item, one block or a bucket of a fluid, read from {@code data/<namespace>/radioactivity/*.json} so packs can
 * add their own (tools/gen_uranium.py writes this mod's):
 * <pre>
 * {
 *   "items":  { "esoterra_core:radium_bead": 1.0, "#forge:ingots/uranium": 0.0006 },
 *   "blocks": { "#esoterra_core:ores/uraninite": 0.002 },
 *   "fluids": { "esoterra_core:radium_solution": 3.2 }      // a bucket's worth
 * }
 * </pre>
 * A block that is radioactive only in some of its states names them, as {@code "esoterra_depths:reactor_pitchblende[awake=true]"}
 * (0.161.0); the block's own line, if it has one, is for the rest.
 *
 * <p>What a stack holds counts as well: a shulker box's items, a Lead Pig's (a hundredth of it gets out, {@link
 * Radiation#LEAD_PIG}), and a bucket's or flask's fluid.
 */
@Mod.EventBusSubscriber(modid = McRemix.ID)
public final class Radioactivity extends SimpleJsonResourceReloadListener {
	private static final Gson GSON = new GsonBuilder().create();
	public static final Radioactivity INSTANCE = new Radioactivity();

	private final Map<ResourceLocation, Float> items = new HashMap<>(), blocks = new HashMap<>(), fluids = new HashMap<>();
	private final Map<ResourceLocation, List<InState>> states = new HashMap<>();
	private final List<Map.Entry<TagKey<Item>, Float>> itemTags = new ArrayList<>();
	private final List<Map.Entry<TagKey<Block>, Float>> blockTags = new ArrayList<>();
	private final List<Map.Entry<TagKey<Fluid>, Float>> fluidTags = new ArrayList<>();
	/** What a block gives while its properties are these. */
	private record InState(Map<String, String> properties, float activity) {
		boolean is(BlockState state) {
			for (Map.Entry<String, String> wanted : properties.entrySet()) {
				Property<?> property = state.getBlock().getStateDefinition().getProperty(wanted.getKey());
				if (property == null || !named(state, property).equals(wanted.getValue()))
					return false;
			}
			return true;
		}

		private static <T extends Comparable<T>> String named(BlockState state, Property<T> property) {
			return property.getName(state.getValue(property));
		}
	}

	// what each item, block (in each of its states) and fluid was found to give, cleared whenever the files or the tags are loaded again
	private final Map<Item, Float> itemCache = new ConcurrentHashMap<>();
	private final Map<BlockState, Float> blockCache = new ConcurrentHashMap<>();
	private final Map<Fluid, Float> fluidCache = new ConcurrentHashMap<>();
	// whether an item can hold a fluid at all, so the rest are never copied to ask
	private static final Map<Item, Boolean> HOLDS_FLUID = new ConcurrentHashMap<>();

	private Radioactivity() {
		super(GSON, "radioactivity");
	}

	@SubscribeEvent
	public static void onReloadListeners(AddReloadListenerEvent event) {
		event.addListener(INSTANCE);
	}

	@SubscribeEvent
	public static void onTagsUpdated(TagsUpdatedEvent event) {
		INSTANCE.forget();
	}

	@Override
	protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager resources, ProfilerFiller profiler) {
		items.clear();
		blocks.clear();
		states.clear();
		fluids.clear();
		itemTags.clear();
		blockTags.clear();
		fluidTags.clear();
		for (Map.Entry<ResourceLocation, JsonElement> file : files.entrySet()) {
			if (!file.getValue().isJsonObject())
				continue;
			JsonObject json = file.getValue().getAsJsonObject();
			read(json, "items", items, itemTags, Registries.ITEM);
			read(json, "blocks", blocks, blockTags, Registries.BLOCK);
			readStates(json);
			read(json, "fluids", fluids, fluidTags, Registries.FLUID);
		}
		forget();
	}

	private static <T> void read(JsonObject json, String key, Map<ResourceLocation, Float> ids,
		List<Map.Entry<TagKey<T>, Float>> tags, ResourceKey<? extends net.minecraft.core.Registry<T>> registry) {
		if (!json.has(key) || !json.get(key).isJsonObject())
			return;
		for (Map.Entry<String, JsonElement> entry : json.getAsJsonObject(key).entrySet()) {
			float activity = entry.getValue().getAsFloat();
			String name = entry.getKey();
			if (name.startsWith("#")) {
				ResourceLocation id = ResourceLocation.tryParse(name.substring(1));
				if (id != null)
					tags.add(Map.entry(TagKey.create(registry, id), activity));
			} else {
				ResourceLocation id = ResourceLocation.tryParse(name);
				if (id != null)
					ids.put(id, activity);
			}
		}
	}

	/** The blocks named with some of their properties, {@code id[name=value,name=value]}. */
	private void readStates(JsonObject json) {
		if (!json.has("blocks") || !json.get("blocks").isJsonObject())
			return;
		for (Map.Entry<String, JsonElement> entry : json.getAsJsonObject("blocks").entrySet()) {
			String name = entry.getKey();
			int open = name.indexOf('[');
			ResourceLocation id = open < 0 || !name.endsWith("]") ? null : ResourceLocation.tryParse(name.substring(0, open));
			if (id == null)
				continue;
			Map<String, String> properties = new HashMap<>();
			for (String each : name.substring(open + 1, name.length() - 1).split(",")) {
				String[] pair = each.split("=", 2);
				if (pair.length == 2)
					properties.put(pair[0].trim(), pair[1].trim());
			}
			states.computeIfAbsent(id, i -> new ArrayList<>()).add(new InState(properties, entry.getValue().getAsFloat()));
		}
	}

	private void forget() {
		itemCache.clear();
		blockCache.clear();
		fluidCache.clear();
	}

	/** The dose a second one of this item gives at a block away, before what it holds. */
	public static float item(Item item) {
		return INSTANCE.itemCache.computeIfAbsent(item, i -> {
			Float own = INSTANCE.items.get(ForgeRegistries.ITEMS.getKey(i));
			if (own != null)
				return own;
			@SuppressWarnings("deprecation")
			var holder = i.builtInRegistryHolder();
			for (Map.Entry<TagKey<Item>, Float> tag : INSTANCE.itemTags)
				if (holder.is(tag.getKey()))
					return tag.getValue();
			return 0f;
		});
	}

	/** The dose a second a block of this gives at a block away. */
	public static float block(BlockState state) {
		return INSTANCE.blockCache.computeIfAbsent(state, s -> {
			ResourceLocation id = ForgeRegistries.BLOCKS.getKey(s.getBlock());
			for (InState some : INSTANCE.states.getOrDefault(id, List.of()))
				if (some.is(s))
					return some.activity;
			Float own = INSTANCE.blocks.get(id);
			if (own != null)
				return own;
			for (Map.Entry<TagKey<Block>, Float> tag : INSTANCE.blockTags)
				if (s.is(tag.getKey()))
					return tag.getValue();
			return 0f;
		});
	}

	public static boolean radioactive(BlockState state) {
		return block(state) > 0;
	}

	/** The dose a second a bucket of this gives at a block away. */
	public static float fluid(Fluid fluid) {
		return INSTANCE.fluidCache.computeIfAbsent(fluid, f -> {
			Float own = INSTANCE.fluids.get(ForgeRegistries.FLUIDS.getKey(f));
			if (own == null) {
				// a running fluid is its still one
				Fluid source = f instanceof net.minecraft.world.level.material.FlowingFluid flowing ? flowing.getSource() : f;
				own = INSTANCE.fluids.get(ForgeRegistries.FLUIDS.getKey(source));
			}
			if (own != null)
				return own;
			@SuppressWarnings("deprecation")
			var holder = f.builtInRegistryHolder();
			for (Map.Entry<TagKey<Fluid>, Float> tag : INSTANCE.fluidTags)
				if (holder.is(tag.getKey()))
					return tag.getValue();
			return 0f;
		});
	}

	/** The dose a second a fluid gives at a block away. */
	public static double of(FluidStack stack) {
		return stack.isEmpty() ? 0 : fluid(stack.getFluid()) * stack.getAmount() / 1000.0;
	}

	/**
	 * The dose a second a whole stack gives at a block away: its items, and what they hold (a shulker box's items, a
	 * lead pig's at a hundredth, a bucket's or flask's fluid).
	 */
	public static double of(ItemStack stack) {
		return of(stack, 0);
	}

	private static double of(ItemStack stack, int depth) {
		if (stack.isEmpty())
			return 0;
		double each = item(stack.getItem());
		// (0.132.0) what a pile has made of it: a slug part burnt, a target part irradiated
		if (stack.getItem() instanceof Varies varies)
			each += varies.radioactivity(stack);
		if (depth < 2) {
			CompoundTag held = BlockItem.getBlockEntityData(stack);
			if (held != null) {
				double inside = 0;
				if (held.contains("Items", Tag.TAG_LIST)) {
					ListTag list = held.getList("Items", Tag.TAG_COMPOUND);
					for (int i = 0; i < list.size(); i++)
						inside += of(ItemStack.of(list.getCompound(i)), depth + 1);
				}
				if (held.contains("Item", Tag.TAG_COMPOUND))
					inside += of(ItemStack.of(held.getCompound("Item")), depth + 1);
				each += inside * (Radiation.isLeadPig(stack) ? Radiation.LEAD_PIG : 1);
			}
			// a bucket's or a flask's fluid, one item's worth
			if (holdsFluid(stack.getItem()))
				each += FluidUtil.getFluidContained(stack).map(Radioactivity::of).orElse(0.0);
		}
		return each * stack.getCount();
	}

	/**
	 * An item whose radioactivity depends on what has been done to it (0.132.0): a fuel slug grows more radioactive as it
	 * burns in a pile, its fission products building up, and a target as it is irradiated. Added to what the data gives
	 * the item.
	 */
	public interface Varies {
		/** The dose a second one of these gives at a block away, beyond what the data gives the item. */
		double radioactivity(ItemStack stack);
	}

	private static boolean holdsFluid(Item item) {
		return HOLDS_FLUID.computeIfAbsent(item,
			i -> new ItemStack(i).getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).isPresent());
	}
}
