package com.mcremix.registry;

import static com.mcremix.McRemix.REGISTRATE;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import com.mcremix.kinetics.WoodSpecies;
import com.mcremix.wood.WoodBlockItem;
import com.mcremix.wood.WoodChestBlock;
import com.mcremix.wood.WoodCraftingTableBlock;
import com.mcremix.wood.WoodTrappedChestBlock;
import com.tterrag.registrate.util.entry.BlockEntry;
import com.tterrag.registrate.util.nullness.NonNullFunction;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;

/**
 * A chest, a trapped chest and a crafting table in every wood but oak, whose are vanilla's (Taran, 0.66.0), each made
 * from its own planks and drawn as vanilla's in its wood's colours. They are vanilla's blocks in all but their wood: as
 * strong, sounding and looking on maps as their planks, never burning if those don't. Their textures, models, recipes,
 * loot, tags and names come from tools/gen_wood.py.
 */
public class ModWoodBlocks {
	public enum Kind {
		CHEST("chest"), TRAPPED_CHEST("trapped_chest"), CRAFTING_TABLE("crafting_table");

		public final String suffix;

		Kind(String suffix) {
			this.suffix = suffix;
		}

		public String id(WoodSpecies wood) {
			return wood.id + "_" + suffix;
		}
	}

	/** The woods with their own, in WoodSpecies' order: every one but oak. */
	public static final List<WoodSpecies> WOODS =
		Arrays.stream(WoodSpecies.values()).filter(wood -> wood != WoodSpecies.OAK).toList();

	private static final Map<Kind, Map<WoodSpecies, BlockEntry<? extends Block>>> BLOCKS = new EnumMap<>(Kind.class);

	static {
		for (Kind kind : Kind.values()) {
			Map<WoodSpecies, BlockEntry<? extends Block>> blocks = new EnumMap<>(WoodSpecies.class);
			BLOCKS.put(kind, blocks);
			for (WoodSpecies wood : WOODS)
				blocks.put(wood, switch (kind) {
					case CHEST -> register(kind, wood, p -> new WoodChestBlock(p, wood));
					case TRAPPED_CHEST -> register(kind, wood, p -> new WoodTrappedChestBlock(p, wood));
					case CRAFTING_TABLE -> register(kind, wood, p -> new WoodCraftingTableBlock(p, wood));
				});
		}
	}

	/** A wood's own of a kind, or vanilla's for oak. */
	public static Block get(Kind kind, WoodSpecies wood) {
		if (wood == WoodSpecies.OAK)
			return switch (kind) {
				case CHEST -> Blocks.CHEST;
				case TRAPPED_CHEST -> Blocks.TRAPPED_CHEST;
				case CRAFTING_TABLE -> Blocks.CRAFTING_TABLE;
			};
		return BLOCKS.get(kind).get(wood).get();
	}

	/** Whether an item is one of these, which go in vanilla's tabs beside vanilla's rather than in this mod's. */
	public static boolean isWoodItem(Item item) {
		return item instanceof WoodBlockItem;
	}

	private static <B extends Block> BlockEntry<B> register(Kind kind, WoodSpecies wood,
		NonNullFunction<BlockBehaviour.Properties, B> factory) {
		return REGISTRATE.block(kind.id(wood), factory)
			.properties(p -> properties(p, wood))
			.item((block, p) -> new WoodBlockItem(block, p, wood))
			.build()
			.register();
	}

	/**
	 * Vanilla's chest's and crafting table's (hardness 2.5, a bass note block under them), with the sound and map
	 * colour of the wood's planks; lava sets them alight unless the wood is crimson or warped.
	 */
	private static BlockBehaviour.Properties properties(BlockBehaviour.Properties p, WoodSpecies wood) {
		Block planks = wood.planks.get();
		p = p.mapColor(planks.defaultMapColor()).instrument(NoteBlockInstrument.BASS).strength(2.5f)
			.sound(planks.defaultBlockState().getSoundType());
		return wood.fireproof ? p : p.ignitedByLava();
	}

	/**
	 * Each wood's crafting table after vanilla's in the Functional Blocks tab, its chest after vanilla's chest there,
	 * and its trapped chest after vanilla's in Redstone Blocks, where vanilla keeps its own.
	 */
	public static void fillTabs(BuildCreativeModeTabContentsEvent event) {
		if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
			after(event, Items.CRAFTING_TABLE, Kind.CRAFTING_TABLE);
			after(event, Items.CHEST, Kind.CHEST);
		} else if (event.getTabKey() == CreativeModeTabs.REDSTONE_BLOCKS)
			after(event, Items.TRAPPED_CHEST, Kind.TRAPPED_CHEST);
	}

	private static void after(BuildCreativeModeTabContentsEvent event, ItemLike vanilla, Kind kind) {
		ItemStack previous = new ItemStack(vanilla);
		boolean found = event.getEntries().contains(previous);
		List<ItemStack> ours = new ArrayList<>();
		for (WoodSpecies wood : WOODS)
			ours.add(new ItemStack(get(kind, wood)));
		for (ItemStack stack : ours) {
			// another mod may have taken vanilla's out: then ours go at the end of the tab
			if (found)
				event.getEntries().putAfter(previous, stack, CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS);
			else
				event.accept(stack);
			previous = stack;
			found = true;
		}
	}

	/** Every one of these blocks' items, for tests. */
	public static List<BlockItem> items() {
		List<BlockItem> items = new ArrayList<>();
		for (Kind kind : Kind.values())
			for (WoodSpecies wood : WOODS)
				items.add((BlockItem) get(kind, wood).asItem());
		return items;
	}

	public static void register() {
	}
}
