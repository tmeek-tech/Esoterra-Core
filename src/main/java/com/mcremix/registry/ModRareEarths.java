package com.mcremix.registry;

import static com.mcremix.McRemix.REGISTRATE;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.mcremix.client.SeparationCellRenderer;
import com.mcremix.rareearths.SeparationCellBlock;
import com.mcremix.rareearths.SeparationCellBlockEntity;
import com.simibubi.create.foundation.data.SharedProperties;
import com.tterrag.registrate.util.entry.BlockEntityEntry;
import com.tterrag.registrate.util.entry.BlockEntry;
import com.tterrag.registrate.util.entry.ItemEntry;

import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.material.MapColor;

/**
 * The element goal's eighth stage (0.129.0; design/periodic-table.md): the separation bank, and out of it scandium,
 * yttrium, the lanthanides but promethium, zirconium, hafnium, niobium, tantalum and thorium, on the picks of cards 70
 * to 78.
 * <ul>
 * <li><b>Heavy sand</b> (card 70): the heavy grains that waves leave in dark layers under a beach, and rivers among
 * their stream tin. Power Grid's Electromagnet pulls its weakly magnetic grains apart, monazite and xenotime, and leaves
 * zircon.</li>
 * <li><b>The separation bank</b> ({@link SeparationCellBlock}, card 71): steel cells in a row up to 32, a Mechanical
 * Mixer over each. A liquor of rare earths poured in at one end comes out element by element along the row, each at its
 * own cell, in the extractant floating in the cells: naphthenic acid, washed out of the column's warm kerosene with
 * caustic soda, in kerosene (card 73). The solvent stays in the cells (card 72); neighbours like praseodymium and
 * neodymium need four cells between their outlets, so monazite's liquor takes 12 cells, xenotime's 24 (card 74).</li>
 * <li><b>Monazite</b>, cracked in hot caustic soda and taken up in hydrochloric acid, leaves thorium behind; bleach
 * takes out cerium; the bank parts the rest. <b>Xenotime</b>, cracked Blazing and taken up in sulfuric acid with zinc,
 * gives up its europium as the sulfate; the bank parts the rest, yttrium last.</li>
 * <li>The forms (card 75): lanthanum, cerium, praseodymium and neodymium cast in ingots from the Electrolyser;
 * samarium, europium, thulium and ytterbium distilled off lanthanum as crystals; gadolinium, terbium, dysprosium,
 * holmium, erbium, lutetium, yttrium, scandium and thorium as buttons from their fluorides and calcium in a Thermite
 * Crucible; zirconium and hafnium as ingots by the Kroll process; niobium a button by thermite; tantalum sintered
 * bars.</li>
 * <li><b>Zircon</b> chlorinated as rutile is and reduced by magnesium gives zirconium; its liquor in the bank gives up
 * its hafnium. <b>Columbite</b>, out of pegmatite dikes, in hydrofluoric acid gives tantalum and niobium in the bank.
 * <b>Red mud</b> in hydrochloric acid gives scandium.</li>
 * </ul>
 * Models, textures, recipes, tags and text come from tools/gen_rare_earths.py and tools/art_rare_earths.py; the
 * liquors and solvents are {@link com.mcremix.fluids.Chemical}s, the four cast metals
 * {@link com.mcremix.fluids.MoltenMetal}s.
 */
public class ModRareEarths {
	/** The elements made by fluoride and calcium in a Thermite Crucible, as buttons (card 75). */
	public static final List<String> CALCIUM_REDUCED = List.of("gadolinium", "terbium", "dysprosium", "holmium",
		"erbium", "lutetium", "yttrium", "scandium", "thorium");
	/** The four that boil off lanthanum as a vapour, set into crystals by a coil condenser (card 75). */
	public static final List<String> DISTILLED = List.of("samarium", "europium", "thulium", "ytterbium");
	/** The four cast as ingots from the Electrolyser's melt (card 75). */
	public static final List<String> CAST = List.of("lanthanum", "cerium", "praseodymium", "neodymium");

	private static final Map<String, ItemEntry<Item>> ITEMS = new LinkedHashMap<>();

	// ------------------------------------------------------------------------------------------------ the sands

	/** The heavy grains a beach's waves leave behind: zircon, monazite and xenotime, mostly zircon. */
	public static final ItemEntry<Item> HEAVY_SAND = item("heavy_sand");
	/** Zirconium silicate, the heavy sand's commonest grain, which no magnet pulls. */
	public static final ItemEntry<Item> ZIRCON = item("zircon");
	/** The light rare earths' phosphate, with thorium: honey-brown grains. */
	public static final ItemEntry<Item> MONAZITE = item("monazite");
	/** Yttrium's phosphate, with the heavy rare earths. */
	public static final ItemEntry<Item> XENOTIME = item("xenotime");
	/** Iron and manganese niobate, with tantalum: black prisms out of pegmatite. */
	public static final ItemEntry<Item> COLUMBITE = item("columbite");

	// ------------------------------------------------------------------------------------------------ the bank

	/** A cell of a separation bank, an open steel trough a block long. */
	public static final BlockEntry<SeparationCellBlock> SEPARATION_CELL = REGISTRATE
		.block("separation_cell", SeparationCellBlock::new)
		.initialProperties(SharedProperties::softMetal)
		.properties(p -> p.mapColor(MapColor.COLOR_GRAY).sound(SoundType.NETHERITE_BLOCK).requiresCorrectToolForDrops()
			.strength(3f, 6f).noOcclusion())
		.addLayer(() -> RenderType::cutout)
		.simpleItem()
		.register();

	public static final BlockEntityEntry<SeparationCellBlockEntity> SEPARATION_CELL_BE = REGISTRATE
		.blockEntity("separation_cell", SeparationCellBlockEntity::new)
		.validBlocks(SEPARATION_CELL)
		.renderer(() -> SeparationCellRenderer::new)
		.register();

	// ------------------------------------------------------------------------------------------------ monazite and xenotime

	/** Monazite cooked in hot caustic soda: its rare earths and thorium as hydroxides, its phosphate washed out. */
	public static final ItemEntry<Item> CRACKED_MONAZITE = item("cracked_monazite");
	/** Xenotime fused with caustic soda at Blazing: tougher than monazite, it opens only there. */
	public static final ItemEntry<Item> CRACKED_XENOTIME = item("cracked_xenotime");
	/** What hydrochloric acid leaves of cracked monazite: thorium's hydroxide, which it does not take up. */
	public static final ItemEntry<Item> THORIUM_HYDROXIDE = item("thorium_hydroxide");
	/** Cerium, the one rare earth bleach raises to a higher charge, falling out of the liquor yellow. */
	public static final ItemEntry<Item> CERIC_HYDROXIDE = item("ceric_hydroxide");
	/** Europium, which zinc brings down to a lower charge, falling out of the liquor as the sulfate. */
	public static final ItemEntry<Item> EUROPIUM_SULFATE = item("europium_sulfate");

	// ------------------------------------------------------------------------------------------------ oxides

	/** Cerium's oxide: the polishing powder glass is finished with. */
	public static final ItemEntry<Item> CERIA = item("ceria");
	public static final ItemEntry<Item> LANTHANUM_OXIDE = item("lanthanum_oxide");
	public static final ItemEntry<Item> PRASEODYMIUM_OXIDE = item("praseodymium_oxide");
	public static final ItemEntry<Item> NEODYMIUM_OXIDE = item("neodymium_oxide");
	public static final ItemEntry<Item> SAMARIUM_OXIDE = item("samarium_oxide");
	public static final ItemEntry<Item> EUROPIUM_OXIDE = item("europium_oxide");
	public static final ItemEntry<Item> THULIUM_OXIDE = item("thulium_oxide");
	public static final ItemEntry<Item> YTTERBIUM_OXIDE = item("ytterbium_oxide");

	// ------------------------------------------------------------------------------------------------ the cast metals

	public static final ItemEntry<Item> LANTHANUM_INGOT = item("lanthanum_ingot");
	public static final ItemEntry<Item> LANTHANUM_NUGGET = item("lanthanum_nugget");
	public static final BlockEntry<Block> LANTHANUM_BLOCK = metalBlock("lanthanum_block", MapColor.METAL);
	public static final ItemEntry<Item> CERIUM_INGOT = item("cerium_ingot");
	public static final ItemEntry<Item> CERIUM_NUGGET = item("cerium_nugget");
	public static final BlockEntry<Block> CERIUM_BLOCK = metalBlock("cerium_block", MapColor.METAL);
	public static final ItemEntry<Item> PRASEODYMIUM_INGOT = item("praseodymium_ingot");
	public static final ItemEntry<Item> PRASEODYMIUM_NUGGET = item("praseodymium_nugget");
	public static final BlockEntry<Block> PRASEODYMIUM_BLOCK = metalBlock("praseodymium_block", MapColor.METAL);
	public static final ItemEntry<Item> NEODYMIUM_INGOT = item("neodymium_ingot");
	public static final ItemEntry<Item> NEODYMIUM_NUGGET = item("neodymium_nugget");
	public static final BlockEntry<Block> NEODYMIUM_BLOCK = metalBlock("neodymium_block", MapColor.METAL);

	// ------------------------------------------------------------------------------------------------ distilled

	static {
		for (String element : DISTILLED)
			item(element + "_crystal");
	}

	// ------------------------------------------------------------------------------------------------ by calcium

	static {
		for (String element : CALCIUM_REDUCED) {
			item(element + "_fluoride");
			item(element + "_charge");
			item(element + "_button");
		}
	}

	// ------------------------------------------------------------------------------------------------ zirconium and hafnium

	/** Zircon and coke bound with pitch, to be chlorinated as rutile is. */
	public static final ItemEntry<Item> ZIRCONIUM_BRIQUETTE = item("zirconium_briquette");
	/** Zirconium as the Kroll process leaves it: a grey sponge, to be melted in an Arc Furnace. */
	public static final ItemEntry<Item> ZIRCONIUM_SPONGE = item("zirconium_sponge");
	public static final ItemEntry<Item> ZIRCONIUM_INGOT = item("zirconium_ingot");
	public static final ItemEntry<Item> ZIRCONIUM_NUGGET = item("zirconium_nugget");
	public static final BlockEntry<Block> ZIRCONIUM_BLOCK = metalBlock("zirconium_block", MapColor.METAL);
	/** Hafnium's oxide, boiled out of the bank's hafnium liquor. */
	public static final ItemEntry<Item> HAFNIA = item("hafnia");
	public static final ItemEntry<Item> HAFNIUM_BRIQUETTE = item("hafnium_briquette");
	public static final ItemEntry<Item> HAFNIUM_SPONGE = item("hafnium_sponge");
	public static final ItemEntry<Item> HAFNIUM_INGOT = item("hafnium_ingot");
	public static final ItemEntry<Item> HAFNIUM_NUGGET = item("hafnium_nugget");
	public static final BlockEntry<Block> HAFNIUM_BLOCK = metalBlock("hafnium_block", MapColor.METAL);

	// ------------------------------------------------------------------------------------------------ niobium and tantalum

	public static final ItemEntry<Item> NIOBIUM_OXIDE = item("niobium_oxide");
	/** Niobium oxide and aluminium powder: a thermite that leaves niobium. */
	public static final ItemEntry<Item> NIOBIUM_THERMITE = item("niobium_thermite");
	public static final ItemEntry<Item> NIOBIUM_BUTTON = item("niobium_button");
	/** Potassium heptafluorotantalate, tantalum's salt, crystallised out of its liquor with potash. */
	public static final ItemEntry<Item> POTASSIUM_TANTALUM_FLUORIDE = item("potassium_tantalum_fluoride");
	public static final ItemEntry<Item> TANTALUM_POWDER = item("tantalum_powder");
	public static final ItemEntry<Item> PRESSED_TANTALUM_BAR = item("pressed_tantalum_bar");
	/** Tantalum sintered by a Sintering Clamp, as tungsten is: no furnace melts it. */
	public static final ItemEntry<Item> TANTALUM_BAR = item("tantalum_bar");

	private static ItemEntry<Item> item(String id) {
		ItemEntry<Item> entry = REGISTRATE.item(id, Item::new).register();
		ITEMS.put(id, entry);
		return entry;
	}

	private static BlockEntry<Block> metalBlock(String id, MapColor colour) {
		return REGISTRATE.block(id, Block::new)
			.initialProperties(() -> Blocks.IRON_BLOCK)
			.properties(p -> p.mapColor(colour).sound(SoundType.METAL))
			.simpleItem()
			.register();
	}

	/** One of this stage's items by its id (no namespace), as the loops above register them. */
	public static Item get(String id) {
		ItemEntry<Item> entry = ITEMS.get(id);
		if (entry == null)
			throw new IllegalArgumentException("no rare earth item " + id);
		return entry.get();
	}

	/** Loads the class, so that its entries are registered in this order. */
	public static void register() {
	}
}
