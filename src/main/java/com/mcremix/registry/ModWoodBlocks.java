package com.mcremix.registry;

import static com.mcremix.McRemix.REGISTRATE;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import com.mcremix.kinetics.WoodSpecies;
import com.mcremix.wood.WoodBarrelBlock;
import com.mcremix.wood.WoodBlockItem;
import com.mcremix.wood.WoodChestBlock;
import com.mcremix.wood.WoodCraftingTableBlock;
import com.mcremix.wood.WoodTrappedChestBlock;
import com.tterrag.registrate.util.entry.BlockEntry;
import com.tterrag.registrate.util.nullness.NonNullFunction;

import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockSource;
import net.minecraft.core.dispenser.OptionalDispenseItemBehavior;
import net.minecraft.world.entity.animal.horse.AbstractChestedHorse;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;

/**
 * A chest, a trapped chest and a crafting table in every wood but oak, whose are vanilla's (Taran, 0.67.0), and a barrel
 * in every wood but spruce, whose is vanilla's (0.73.0), each made from its own planks and drawn in its wood's own look
 * (tools/gen_wood_looks.py). They are vanilla's blocks in all but their wood: as strong, sounding and looking on maps as
 * their planks, never burning if those don't. Their textures, models, recipes, loot, tags and names come from
 * tools/gen_wood.py.
 */
public class ModWoodBlocks {
	public enum Kind {
		CHEST("chest", WoodSpecies.OAK), TRAPPED_CHEST("trapped_chest", WoodSpecies.OAK),
		CRAFTING_TABLE("crafting_table", WoodSpecies.OAK), BARREL("barrel", WoodSpecies.SPRUCE);

		public final String suffix;
		/** The wood vanilla's own is: oak for its chests and crafting table, spruce for its barrel. */
		public final WoodSpecies vanillaWood;

		Kind(String suffix, WoodSpecies vanillaWood) {
			this.suffix = suffix;
			this.vanillaWood = vanillaWood;
		}

		public String id(WoodSpecies wood) {
			return wood.id + "_" + suffix;
		}

		/** The woods with their own of this kind, in WoodSpecies' order: every one but vanilla's. */
		public List<WoodSpecies> woods() {
			return Arrays.stream(WoodSpecies.values()).filter(wood -> wood != vanillaWood).toList();
		}

		/** Vanilla's own. */
		public Block vanilla() {
			return switch (this) {
				case CHEST -> Blocks.CHEST;
				case TRAPPED_CHEST -> Blocks.TRAPPED_CHEST;
				case CRAFTING_TABLE -> Blocks.CRAFTING_TABLE;
				case BARREL -> Blocks.BARREL;
			};
		}
	}

	/** The woods with their own chests and crafting tables, in WoodSpecies' order: every one but oak. */
	public static final List<WoodSpecies> WOODS = Kind.CHEST.woods();

	private static final Map<Kind, Map<WoodSpecies, BlockEntry<? extends Block>>> BLOCKS = new EnumMap<>(Kind.class);

	static {
		for (Kind kind : Kind.values()) {
			Map<WoodSpecies, BlockEntry<? extends Block>> blocks = new EnumMap<>(WoodSpecies.class);
			BLOCKS.put(kind, blocks);
			for (WoodSpecies wood : kind.woods())
				blocks.put(wood, switch (kind) {
					case CHEST -> register(kind, wood, p -> new WoodChestBlock(p, wood));
					case TRAPPED_CHEST -> register(kind, wood, p -> new WoodTrappedChestBlock(p, wood));
					case CRAFTING_TABLE -> register(kind, wood, p -> new WoodCraftingTableBlock(p, wood));
					case BARREL -> register(kind, wood, p -> new WoodBarrelBlock(p, wood));
				});
		}
	}

	/** A wood's own of a kind, or vanilla's for vanilla's wood (oak's chests and table, spruce's barrel). */
	public static Block get(Kind kind, WoodSpecies wood) {
		if (wood == kind.vanillaWood)
			return kind.vanilla();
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
	 * Vanilla's chest's, crafting table's and barrel's (hardness 2.5, a bass note block under them), with the sound and
	 * map colour of the wood's planks; lava sets them alight unless the wood is crimson or warped.
	 */
	private static BlockBehaviour.Properties properties(BlockBehaviour.Properties p, WoodSpecies wood) {
		Block planks = wood.planks.get();
		p = p.mapColor(planks.defaultMapColor()).instrument(NoteBlockInstrument.BASS).strength(2.5f)
			.sound(planks.defaultBlockState().getSoundType());
		return wood.fireproof ? p : p.ignitedByLava();
	}

	/**
	 * Each wood's crafting table after vanilla's in the Functional Blocks tab, and its chest and barrel after vanilla's
	 * there and in Redstone Blocks, where its trapped chest goes after vanilla's: where vanilla keeps its own.
	 */
	public static void fillTabs(BuildCreativeModeTabContentsEvent event) {
		if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
			after(event, Items.CRAFTING_TABLE, Kind.CRAFTING_TABLE);
			after(event, Items.CHEST, Kind.CHEST);
			after(event, Items.BARREL, Kind.BARREL);
		} else if (event.getTabKey() == CreativeModeTabs.REDSTONE_BLOCKS) {
			if (event.getEntries().contains(new ItemStack(Items.CHEST)))
				after(event, Items.CHEST, Kind.CHEST);
			after(event, Items.TRAPPED_CHEST, Kind.TRAPPED_CHEST);
			if (event.getEntries().contains(new ItemStack(Items.BARREL)))
				after(event, Items.BARREL, Kind.BARREL);
		}
	}

	/** The slot a donkey, mule or llama wears its chest in (AbstractChestedHorse.getSlot). */
	private static final int CHEST_SLOT = 499;

	/**
	 * On the common setup's main-thread work: a dispenser fits a wood's chest to a tame donkey, mule or llama in front of
	 * it, as vanilla's dispenser does its own (DispenseItemBehavior), and drops it if there is none. The animal keeps
	 * only that it has a chest, so it is given vanilla's.
	 */
	public static void setup() {
		for (WoodSpecies wood : WOODS)
			DispenserBlock.registerBehavior(get(Kind.CHEST, wood), new OptionalDispenseItemBehavior() {
				@Override
				protected ItemStack execute(BlockSource source, ItemStack stack) {
					BlockPos pos = source.getPos().relative(source.getBlockState().getValue(DispenserBlock.FACING));
					for (AbstractChestedHorse horse : source.getLevel().getEntitiesOfClass(AbstractChestedHorse.class,
						new AABB(pos), animal -> animal.isAlive() && !animal.hasChest()))
						if (horse.isTamed() && horse.getSlot(CHEST_SLOT).set(new ItemStack(Items.CHEST))) {
							stack.shrink(1);
							setSuccess(true);
							return stack;
						}
					return super.execute(source, stack);
				}
			});
	}

	private static void after(BuildCreativeModeTabContentsEvent event, ItemLike vanilla, Kind kind) {
		ItemStack previous = new ItemStack(vanilla);
		boolean found = event.getEntries().contains(previous);
		List<ItemStack> ours = new ArrayList<>();
		for (WoodSpecies wood : kind.woods())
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
			for (WoodSpecies wood : kind.woods())
				items.add((BlockItem) get(kind, wood).asItem());
		return items;
	}

	public static void register() {
	}
}
