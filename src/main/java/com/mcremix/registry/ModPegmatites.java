package com.mcremix.registry;

import static com.mcremix.McRemix.REGISTRATE;

import org.patryk3211.powergrid.collections.ModdedDisplaySources;
import org.patryk3211.powergrid.electricity.battery.BatteryItem;

import com.mcremix.client.ColumnCTBehaviour;
import com.mcremix.client.ModSpriteShifts;
import com.mcremix.pegmatites.LithiumBatteryBlock;
import com.mcremix.pegmatites.LithiumBatteryBlockEntity;
import com.mcremix.pegmatites.LithiumBlock;
import com.mcremix.pegmatites.LithiumItem;
import com.simibubi.create.api.behaviour.display.DisplaySource;
import com.simibubi.create.content.processing.sequenced.SequencedAssemblyItem;
import com.simibubi.create.foundation.data.CreateRegistrate;
import com.tterrag.registrate.util.entry.BlockEntityEntry;
import com.tterrag.registrate.util.entry.BlockEntry;
import com.tterrag.registrate.util.entry.ItemEntry;

import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.material.MapColor;

/**
 * The element goal's seventh stage (0.128.0; design/periodic-table.md): the pegmatites, and lithium, rubidium and
 * caesium out of them, on the picks of cards 61 to 69.
 * <ul>
 * <li><b>Pegmatite</b>, the coarsest granite, in steep dikes through the rock ({@link ModOres#PEGMATITE},
 * ores/Formation PEGMATITE): pale feldspar, grey quartz and silvery mica in crystals a finger long, a building stone
 * with granite's set of shapes (card 61). Spodumene grows all through a dike, lilac lepidolite along its walls, and
 * pollucite at its heart.</li>
 * <li><b>Lithium</b> from spodumene, roasted Searing so acid can take it, leached in sulfuric acid, brought down by soda
 * ash as its carbonate, turned to the chloride, melted and split by the Electrolyser. Ingots, nuggets and blocks (card
 * 62) that fizz away in water (card 63).</li>
 * <li><b>Rubidium</b> and <b>caesium</b> from lepidolite and pollucite, leached in sulfuric acid and crystallised as
 * alums, as they are still parted from potassium; slaked lime takes the alum to the hydroxide, hydrochloric acid that
 * to the chloride, and molten calcium in a Steel Furnace boils the metal out, which a steel condenser catches. Sealed
 * in glass by the Pressurizer (card 62): poured out they burn in air, and in water rubidium bangs and caesium blasts
 * (card 63).</li>
 * <li>Their use (card 6's table): the {@link LithiumBatteryBlock lithium battery}, the real cell's chemistry (card
 * 67), eight times Power Grid's Battery (card 64), that turns a charge past full into heat and runs away burning
 * (cards 65 and 66), in Power Grid's battery recoloured (card 68).</li>
 * </ul>
 * Models, textures, recipes, tags and text come from tools/gen_pegmatites.py and tools/art_pegmatites.py; the
 * liquors, vapours and molten rubidium and caesium are {@link com.mcremix.fluids.Chemical}s, lithium a
 * {@link com.mcremix.fluids.MoltenMetal}.
 */
public class ModPegmatites {
	// ------------------------------------------------------------------------------------------------ the stone

	public static final BlockEntry<StairBlock> PEGMATITE_STAIRS = stairs("pegmatite_stairs", ModOres.PEGMATITE);
	public static final BlockEntry<SlabBlock> PEGMATITE_SLAB = slab("pegmatite_slab");
	public static final BlockEntry<WallBlock> PEGMATITE_WALL = REGISTRATE.block("pegmatite_wall", WallBlock::new)
		.initialProperties(() -> Blocks.GRANITE_WALL)
		.properties(p -> p.mapColor(MapColor.TERRACOTTA_WHITE))
		.simpleItem()
		.register();
	/** Pegmatite cut and polished, its big crystals laid open, as polished granite's are. */
	public static final BlockEntry<Block> POLISHED_PEGMATITE = REGISTRATE.block("polished_pegmatite", Block::new)
		.initialProperties(() -> Blocks.POLISHED_GRANITE)
		.properties(p -> p.mapColor(MapColor.TERRACOTTA_WHITE))
		.simpleItem()
		.register();
	public static final BlockEntry<StairBlock> POLISHED_PEGMATITE_STAIRS = stairs("polished_pegmatite_stairs",
		POLISHED_PEGMATITE);
	public static final BlockEntry<SlabBlock> POLISHED_PEGMATITE_SLAB = slab("polished_pegmatite_slab");

	// ------------------------------------------------------------------------------------------------ the minerals

	/** Lithium's ore: pale grey-green laths of lithium aluminium silicate, the commonest mineral in a dike. */
	public static final ItemEntry<Item> SPODUMENE = item("spodumene");
	/** Lilac flakes of lithium mica, along a dike's walls: its rubidium is the most there is in any rock. */
	public static final ItemEntry<Item> LEPIDOLITE = item("lepidolite");
	/** Caesium's ore, white and glassy, at a dike's heart: caesium aluminium silicate. */
	public static final ItemEntry<Item> POLLUCITE = item("pollucite");

	// ------------------------------------------------------------------------------------------------ lithium

	/** Spodumene roasted Searing: its crystals open up into a form acid can take. */
	public static final ItemEntry<Item> ROASTED_SPODUMENE = item("roasted_spodumene");
	/** Lithium carbonate, brought down out of the liquor by soda ash: what lithium is sold as. */
	public static final ItemEntry<Item> LITHIUM_CARBONATE = item("lithium_carbonate");
	public static final ItemEntry<Item> LITHIUM_CHLORIDE = item("lithium_chloride");
	public static final ItemEntry<LithiumItem> LITHIUM_INGOT = REGISTRATE.item("lithium_ingot", LithiumItem::new)
		.register();
	public static final ItemEntry<LithiumItem> LITHIUM_NUGGET = REGISTRATE.item("lithium_nugget", LithiumItem::new)
		.register();
	public static final BlockEntry<LithiumBlock> LITHIUM_BLOCK = REGISTRATE.block("lithium_block", LithiumBlock::new)
		.initialProperties(() -> Blocks.IRON_BLOCK)
		.properties(p -> p.mapColor(MapColor.METAL).strength(1.5f, 3f).sound(SoundType.METAL))
		.simpleItem()
		.register();

	// ------------------------------------------------------------------------------------------------ rubidium and caesium

	/** Lepidolite's liquor's alum: potassium's, with rubidium's and caesium's in it. */
	public static final ItemEntry<Item> MIXED_ALUM = item("mixed_alum");
	/** Potash alum, what is left when rubidium's is out: fired, it gives back alumina. */
	public static final ItemEntry<Item> POTASH_ALUM = item("potash_alum");
	public static final ItemEntry<Item> RUBIDIUM_ALUM = item("rubidium_alum");
	public static final ItemEntry<Item> CAESIUM_ALUM = item("caesium_alum");
	public static final ItemEntry<Item> RUBIDIUM_CHLORIDE = item("rubidium_chloride");
	public static final ItemEntry<Item> CAESIUM_CHLORIDE = item("caesium_chloride");
	/** Rubidium sealed in glass by a Pressurizer, as it is sold: in air it would catch fire. */
	public static final ItemEntry<Item> RUBIDIUM_AMPOULE = item("rubidium_ampoule");
	public static final ItemEntry<Item> CAESIUM_AMPOULE = item("caesium_ampoule");

	// ------------------------------------------------------------------------------------------------ the lithium cell

	/** Lithium carbonate and cobalt oxide ground together, to be fired. */
	public static final ItemEntry<Item> LITHIUM_COBALT_BLEND = item("lithium_cobalt_blend");
	/** The blend fired Searing: lithium cobalt oxide, the cell's positive plate's coating. */
	public static final ItemEntry<Item> LITHIUM_COBALT_OXIDE = item("lithium_cobalt_oxide");
	/** Aluminium sheet coated with lithium cobalt oxide: the cell's positive plate. */
	public static final ItemEntry<Item> CATHODE_SHEET = item("cathode_sheet");
	/** Copper sheet coated with coke: the negative plate, which takes the lithium up between its layers. */
	public static final ItemEntry<Item> ANODE_SHEET = item("anode_sheet");
	/** Polyethylene pressed thin and full of pores: it keeps the plates apart and lets the lithium through. */
	public static final ItemEntry<Item> SEPARATOR_FILM = item("separator_film");
	/** The plates and separators wound together, as tight as a roll of tape. */
	public static final ItemEntry<Item> JELLY_ROLL = item("jelly_roll");
	public static final ItemEntry<Item> LITHIUM_FLUORIDE = item("lithium_fluoride");
	/** The electrolyte's salt, made of lithium fluoride and phosphorus pentafluoride. */
	public static final ItemEntry<Item> LITHIUM_HEXAFLUOROPHOSPHATE = item("lithium_hexafluorophosphate");
	public static final ItemEntry<SequencedAssemblyItem> INCOMPLETE_LITHIUM_CELL = REGISTRATE
		.item("incomplete_lithium_cell", SequencedAssemblyItem::new)
		.register();
	/** A jelly roll canned in aluminium with its electrolyte: one cell, 3.7 volts. */
	public static final ItemEntry<Item> LITHIUM_CELL = item("lithium_cell");
	public static final ItemEntry<SequencedAssemblyItem> INCOMPLETE_LITHIUM_BATTERY = REGISTRATE
		.item("incomplete_lithium_battery", SequencedAssemblyItem::new)
		.register();

	/**
	 * The lithium battery: Power Grid's Battery eight times over, in an aluminium shell with cobalt-blue bands (card
	 * 68). Its sides and top join up across the battery as Power Grid's do, and Display Links read it.
	 */
	public static final BlockEntry<LithiumBatteryBlock> LITHIUM_BATTERY = REGISTRATE
		.block("lithium_battery", LithiumBatteryBlock::new)
		.initialProperties(() -> Blocks.IRON_BLOCK)
		.properties(p -> p.mapColor(MapColor.COLOR_LIGHT_BLUE).sound(SoundType.NETHERITE_BLOCK)
			.requiresCorrectToolForDrops().strength(3f, 6f))
		.transform(DisplaySource.displaySource(ModdedDisplaySources.BATTERY))
		.onRegister(CreateRegistrate.connectedTextures(() -> new ColumnCTBehaviour(ModSpriteShifts.LITHIUM_BATTERY)))
		.item(BatteryItem::new)
		.build()
		.register();

	public static final BlockEntityEntry<LithiumBatteryBlockEntity> LITHIUM_BATTERY_BE = REGISTRATE
		.blockEntity("lithium_battery", LithiumBatteryBlockEntity::new)
		.validBlocks(LITHIUM_BATTERY)
		.register();

	/** What a lithium battery that ran away leaves: its shell, sooted and split. Crushed, its cobalt comes back. */
	public static final BlockEntry<Block> BURNT_LITHIUM_BATTERY = REGISTRATE
		.block("burnt_lithium_battery", Block::new)
		.initialProperties(() -> Blocks.IRON_BLOCK)
		.properties(p -> p.mapColor(MapColor.COLOR_BLACK).sound(SoundType.NETHERITE_BLOCK).requiresCorrectToolForDrops()
			.strength(2f, 6f))
		.simpleItem()
		.register();

	private static ItemEntry<Item> item(String id) {
		return REGISTRATE.item(id, Item::new).register();
	}

	private static BlockEntry<StairBlock> stairs(String id, BlockEntry<Block> base) {
		return REGISTRATE.block(id, p -> new StairBlock(base::getDefaultState, p))
			.initialProperties(() -> Blocks.GRANITE_STAIRS)
			.properties(p -> p.mapColor(MapColor.TERRACOTTA_WHITE))
			.simpleItem()
			.register();
	}

	private static BlockEntry<SlabBlock> slab(String id) {
		return REGISTRATE.block(id, SlabBlock::new)
			.initialProperties(() -> Blocks.GRANITE_SLAB)
			.properties(p -> p.mapColor(MapColor.TERRACOTTA_WHITE))
			.simpleItem()
			.register();
	}

	/** Loads the class, so that its entries are registered in this order, and gives the battery its heat settings. */
	public static void register() {
		LithiumBatteryBlock.registerThermals();
	}
}
