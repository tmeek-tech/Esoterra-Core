package com.mcremix.registry;

import static com.mcremix.McRemix.REGISTRATE;

import java.util.LinkedHashMap;
import java.util.Map;

import com.mcremix.pile.ControlRodBlock;
import com.mcremix.pile.FuelChannelBlock;
import com.mcremix.pile.FuelChannelBlockEntity;
import com.mcremix.pile.FuelSlugItem;
import com.mcremix.pile.GraphiteBlock;
import com.mcremix.pile.Piles;
import com.mcremix.pile.TargetItem;
import com.simibubi.create.api.boiler.BoilerHeater;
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
 * The element goal's tenth stage (0.132.0): the graphite pile, and the elements no ore holds that it makes, on the picks
 * of cards 103 to 117.
 * <ul>
 * <li><b>The pile</b>: blocks of graphite, baked from petroleum coke and pitch and turned to graphite in the Arc Furnace,
 * stacked five or more a side, with fuel channels through it every other row (card 104; five rather than eight since
 * 0.139.0). Slugs of uranium canned in
 * aluminium, or later zirconium, are pushed through the channels, a fresh one in at one end shoving a spent one out of
 * the other (card 103); control rods carried in and out by Create's contraptions hold it (cards 105, 109), gadolinium
 * solution let into a shaft stops it (card 115), and Create's boilers on its top draw its heat (card 106). Too hot, a
 * can fails and the slug burns, smoking radioactive smoke until water reaches the line (card 107). A neutron source
 * starts it (card 108). {@link com.mcremix.pile.PileModel} has the physics.</li>
 * <li><b>Spent fuel</b>, deadly, dissolved in nitric acid, its krypton and xenon given off, its liquor parted by the
 * separation bank into uranium, plutonium, neptunium, technetium, promethium and fission waste (card 110), the waste
 * fired with boron oxide and sand into glass (card 114).</li>
 * <li><b>Targets</b> pushed through in place of slugs (card 111): bismuth to polonium, plutonium to americium and
 * curium, and curium, where the flux is thickest, to berkelium, californium, einsteinium and fermium.</li>
 * <li><b>The metals</b> (card 112): technetium as a sintered bar, polonium as a bead, neptunium and plutonium as
 * buttons calcium leaves, americium and curium as buttons barium leaves, promethium, berkelium and californium as
 * buttons lithium leaves, einsteinium and fermium as a film on a platinum disc.</li>
 * </ul>
 * Models, textures, recipes, tags and text come from tools/gen_pile.py and tools/art_pile.py.
 */
public class ModPile {
	private static final Map<String, ItemEntry<Item>> ITEMS = new LinkedHashMap<>();

	// ------------------------------------------------------------------------------------------------ graphite

	/** Petroleum coke kneaded hot with pitch and pressed: soft, black and greasy. */
	public static final ItemEntry<Item> GREEN_CARBON_BLANK = item("green_carbon_blank");
	/** The same baked, its pitch turned to carbon: hard, and still not graphite. */
	public static final ItemEntry<Item> BAKED_CARBON_BLANK = item("baked_carbon_blank");

	/**
	 * Graphite pure enough for a pile: a block of it slows neutrons without taking them. Machined bars, laid like logs,
	 * so the bars of a pile run the way its channels do. Under a boiler, a running pile's graphite heats it
	 * ({@link Piles#boilerHeat}). A pile run hot glows red on its outside (0.139.0, {@link GraphiteBlock}).
	 */
	public static final BlockEntry<GraphiteBlock> GRAPHITE_BLOCK = REGISTRATE
		.block("graphite_block", GraphiteBlock::new)
		.initialProperties(() -> Blocks.STONE)
		.properties(p -> p.mapColor(MapColor.COLOR_GRAY).sound(SoundType.DEEPSLATE).requiresCorrectToolForDrops()
			.strength(2.5f, 6f).lightLevel(GraphiteBlock::lightLevel))
		.onRegister(block -> BoilerHeater.REGISTRY.register(block, Piles::boilerHeat))
		.simpleItem()
		.register();

	/**
	 * A block of graphite bored through and lined with an aluminium tube, for a line of slugs. Its bore is open at its
	 * ends (0.139.0), so it is cut out; running, it lights by its glow (FuelChannelBlock#lightLevel).
	 */
	public static final BlockEntry<FuelChannelBlock> FUEL_CHANNEL = REGISTRATE.block("fuel_channel", FuelChannelBlock::new)
		.initialProperties(() -> Blocks.STONE)
		.properties(p -> p.mapColor(MapColor.COLOR_GRAY).sound(SoundType.DEEPSLATE).requiresCorrectToolForDrops()
			.strength(2.5f, 6f).lightLevel(FuelChannelBlock::lightLevel))
		.addLayer(() -> RenderType::cutout)
		.onRegister(block -> BoilerHeater.REGISTRY.register(block, Piles::boilerHeat))
		.simpleItem()
		.register();

	public static final BlockEntityEntry<FuelChannelBlockEntity> FUEL_CHANNEL_BE = REGISTRATE
		.blockEntity("fuel_channel", FuelChannelBlockEntity::new)
		.validBlocks(FUEL_CHANNEL)
		.register();

	// ------------------------------------------------------------------------------------------------ fuel

	/** Zirconium pressed thin: it lets neutrons by and holds to 1,200 C, so the later slugs are canned in it. */
	public static final ItemEntry<Item> ZIRCONIUM_SHEET = item("zirconium_sheet");
	public static final ItemEntry<FuelSlugItem> FUEL_SLUG = REGISTRATE
		.item("fuel_slug", p -> new FuelSlugItem(p, FuelSlugItem.Can.ALUMINIUM))
		.register();
	public static final ItemEntry<FuelSlugItem> ZIRCONIUM_FUEL_SLUG = REGISTRATE
		.item("zirconium_fuel_slug", p -> new FuelSlugItem(p, FuelSlugItem.Can.ZIRCONIUM))
		.register();
	/** A slug that has made all it will: hot with fission products, plutonium in it. */
	public static final ItemEntry<Item> SPENT_FUEL_SLUG = item("spent_fuel_slug");
	/** What is left of a slug whose can failed and that burnt. */
	public static final ItemEntry<Item> BURNT_FUEL_SLUG = item("burnt_fuel_slug");

	// ------------------------------------------------------------------------------------------------ control rods

	public static final ItemEntry<Item> BORON_CARBIDE_BRIQUETTE = item("boron_carbide_briquette");
	/** Boron carbide, nearly as hard as diamond: its boron takes neutrons. */
	public static final ItemEntry<Item> BORON_CARBIDE = item("boron_carbide");
	/** Silver with a fifth as much indium and a little cadmium: between them they take neutrons of every speed. */
	public static final ItemEntry<Item> SILVER_INDIUM_CADMIUM_INGOT = item("silver_indium_cadmium_ingot");

	public static final BlockEntry<ControlRodBlock> BORON_CARBIDE_CONTROL_ROD = rod("boron_carbide_control_rod",
		ControlRodBlock.Kind.BORON_CARBIDE);
	public static final BlockEntry<ControlRodBlock> CADMIUM_CONTROL_ROD = rod("cadmium_control_rod",
		ControlRodBlock.Kind.CADMIUM);
	public static final BlockEntry<ControlRodBlock> SILVER_INDIUM_CADMIUM_CONTROL_ROD = rod(
		"silver_indium_cadmium_control_rod", ControlRodBlock.Kind.SILVER_INDIUM_CADMIUM);
	public static final BlockEntry<ControlRodBlock> HAFNIUM_CONTROL_ROD = rod("hafnium_control_rod",
		ControlRodBlock.Kind.HAFNIUM);

	// ------------------------------------------------------------------------------------------------ sources

	/** Radium mixed with beryllium in a steel capsule: radium's alpha rays knock neutrons out of the beryllium. */
	public static final ItemEntry<Item> RADIUM_BERYLLIUM_SOURCE = source("radium_beryllium_source");
	/** The same with americium, twice as strong, and much gentler to carry. */
	public static final ItemEntry<Item> AMERICIUM_BERYLLIUM_SOURCE = source("americium_beryllium_source");
	/** A speck of californium, which gives neutrons by itself, by splitting. */
	public static final ItemEntry<Item> CALIFORNIUM_SOURCE = source("californium_source");

	// ------------------------------------------------------------------------------------------------ targets

	public static final ItemEntry<TargetItem> BISMUTH_TARGET = target("bismuth_target", 3);
	public static final ItemEntry<TargetItem> PLUTONIUM_TARGET = target("plutonium_target", 4);
	public static final ItemEntry<TargetItem> CURIUM_TARGET = target("curium_target", 8);
	public static final ItemEntry<Item> IRRADIATED_BISMUTH_TARGET = item("irradiated_bismuth_target");
	public static final ItemEntry<Item> IRRADIATED_PLUTONIUM_TARGET = item("irradiated_plutonium_target");
	public static final ItemEntry<Item> IRRADIATED_CURIUM_TARGET = item("irradiated_curium_target");

	// ------------------------------------------------------------------------------------------------ technetium, polonium

	/** Ammonium pertechnetate, the salt technetium is sold as: white crystals. */
	public static final ItemEntry<Item> AMMONIUM_PERTECHNETATE = item("ammonium_pertechnetate");
	public static final ItemEntry<Item> TECHNETIUM_POWDER = item("technetium_powder");
	public static final ItemEntry<Item> PRESSED_TECHNETIUM_BAR = item("pressed_technetium_bar");
	public static final ItemEntry<Item> TECHNETIUM_BAR = item("technetium_bar");
	/** A silver nugget that polonium has plated itself onto out of its acid. */
	public static final ItemEntry<Item> POLONIUM_PLATED_SILVER = item("polonium_plated_silver");
	public static final ItemEntry<Item> POLONIUM_BEAD = item("polonium_bead");

	// ------------------------------------------------------------------------------------------------ the actinides and promethium

	public static final ItemEntry<Item> NEPTUNIUM_FLUORIDE = item("neptunium_fluoride");
	public static final ItemEntry<Item> NEPTUNIUM_CHARGE = item("neptunium_charge");
	public static final ItemEntry<Item> NEPTUNIUM_BUTTON = item("neptunium_button");
	public static final ItemEntry<Item> PLUTONIUM_FLUORIDE = item("plutonium_fluoride");
	public static final ItemEntry<Item> PLUTONIUM_CHARGE = item("plutonium_charge");
	public static final ItemEntry<Item> PLUTONIUM_BUTTON = item("plutonium_button");
	public static final ItemEntry<Item> AMERICIUM_FLUORIDE = item("americium_fluoride");
	public static final ItemEntry<Item> AMERICIUM_CHARGE = item("americium_charge");
	public static final ItemEntry<Item> AMERICIUM_BUTTON = item("americium_button");
	public static final ItemEntry<Item> CURIUM_FLUORIDE = item("curium_fluoride");
	public static final ItemEntry<Item> CURIUM_CHARGE = item("curium_charge");
	public static final ItemEntry<Item> CURIUM_BUTTON = item("curium_button");
	public static final ItemEntry<Item> PROMETHIUM_FLUORIDE = item("promethium_fluoride");
	public static final ItemEntry<Item> PROMETHIUM_CHARGE = item("promethium_charge");
	public static final ItemEntry<Item> PROMETHIUM_BUTTON = item("promethium_button");
	public static final ItemEntry<Item> BERKELIUM_FLUORIDE = item("berkelium_fluoride");
	public static final ItemEntry<Item> BERKELIUM_CHARGE = item("berkelium_charge");
	public static final ItemEntry<Item> BERKELIUM_BUTTON = item("berkelium_button");
	public static final ItemEntry<Item> CALIFORNIUM_FLUORIDE = item("californium_fluoride");
	public static final ItemEntry<Item> CALIFORNIUM_CHARGE = item("californium_charge");
	public static final ItemEntry<Item> CALIFORNIUM_BUTTON = item("californium_button");
	/** A disc of platinum pressed from a nugget, for a film of a metal too scarce to make a button of. */
	public static final ItemEntry<Item> PLATINUM_DISC = item("platinum_disc");
	public static final ItemEntry<Item> EINSTEINIUM_FILM = item("einsteinium_film");
	public static final ItemEntry<Item> FERMIUM_FILM = item("fermium_film");

	// ------------------------------------------------------------------------------------------------ waste

	/** Fission waste liquor dried and roasted: a brown, crumbly, deadly cake. */
	public static final ItemEntry<Item> CALCINED_WASTE = item("calcined_waste");
	/** Calcined waste mixed with boron oxide and sand, ready to be fired into glass. */
	public static final ItemEntry<Item> WASTE_GLASS_BATCH = item("waste_glass_batch");
	/** Fission waste locked into borosilicate glass: it gives off radiation for centuries, but nothing leaches out. */
	public static final BlockEntry<Block> VITRIFIED_WASTE = REGISTRATE.block("vitrified_waste", Block::new)
		.initialProperties(() -> Blocks.STONE)
		.properties(p -> p.mapColor(MapColor.COLOR_BROWN).sound(SoundType.GLASS).requiresCorrectToolForDrops()
			.strength(3f, 9f))
		.simpleItem()
		.register();

	private static ItemEntry<Item> item(String id) {
		ItemEntry<Item> entry = REGISTRATE.item(id, Item::new).register();
		ITEMS.put(id, entry);
		return entry;
	}

	private static ItemEntry<Item> source(String id) {
		ItemEntry<Item> entry = REGISTRATE.item(id, Item::new).properties(p -> p.stacksTo(16)).register();
		ITEMS.put(id, entry);
		return entry;
	}

	private static ItemEntry<TargetItem> target(String id, double done) {
		return REGISTRATE.item(id, p -> new TargetItem(p, done)).register();
	}

	private static BlockEntry<ControlRodBlock> rod(String id, ControlRodBlock.Kind kind) {
		return REGISTRATE.block(id, p -> new ControlRodBlock(p, kind))
			.initialProperties(() -> Blocks.IRON_BLOCK)
			.properties(p -> p.mapColor(MapColor.METAL).sound(SoundType.METAL).requiresCorrectToolForDrops()
				.strength(3f, 6f).noOcclusion())
			.addLayer(() -> RenderType::cutout)
			.simpleItem()
			.register();
	}

	/** One of this stage's plain items by its id (no namespace). */
	public static Item get(String id) {
		ItemEntry<Item> entry = ITEMS.get(id);
		if (entry == null)
			throw new IllegalArgumentException("no item " + id + " in stage 10");
		return entry.get();
	}

	/** Loads the class, so its entries are registered in this order. */
	public static void register() {}
}
