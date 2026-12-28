package com.mcremix.registry;

import static com.mcremix.McRemix.REGISTRATE;

import com.mcremix.platinum.PalladiumMembraneBlock;
import com.mcremix.platinum.PalladiumMembraneBlockEntity;
import com.mcremix.platinum.ThermocoupleBlock;
import com.mcremix.platinum.ThermocoupleBlockEntity;
import com.tterrag.registrate.util.entry.BlockEntityEntry;
import com.tterrag.registrate.util.entry.BlockEntry;
import com.tterrag.registrate.util.entry.ItemEntry;

import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

/**
 * The element goal's fifth stage (0.126.0; design/periodic-table.md): the platinum metals, parted out of crude platinum
 * by aqua regia.
 * <ul>
 * <li>A crude nugget dissolves in a quarter bucket of aqua regia, heated, into platinum liquor; one nugget in four leaves
 * a black residue that no acid touches (card 46).</li>
 * <li>Ammonium chloride brings the platinum down as a yellow salt, fired Hot into platinum sponge, hot-pressed nine to an
 * ingot. The liquor left is palladium's: ammonia in a vat brings palladium down as a pale salt, fired to sponge, and
 * leaves rhodium's liquor, boiled down to a dark red salt that hydrogen in a Steel Furnace turns to sponge.</li>
 * <li>The residue, fused with soda ash and saltpetre and stirred into water under chlorine in a vat, gives off ruthenium
 * tetroxide; hydrogen in a Steel Furnace turns that to a powder (card 48's forms).</li>
 * <li>Osmium and iridium came out of the residue too until 0.160.0. Now they come only from the moon's meteorites
 * ({@link ModMoon#METEORITE_RESIDUE}), osmium as its tetroxide (card 47: an escaping cloud of it blinds) and iridium as
 * its oxide, and hydrogen in a Steel Furnace turns the one to a powder and the other to sponge.</li>
 * <li>Their uses (card 6's table): the {@link ThermocoupleBlock thermocouple}, platinum wire against platinum-rhodium
 * wire, giving a redstone signal by the heat of what it is bolted to (card 50), and the {@link PalladiumMembraneBlock
 * palladium membrane}, parting fuel gas over heat into hydrogen and methane (card 49).</li>
 * </ul>
 * Models, textures, recipes, tags and text come from tools/gen_platinum.py and tools/art_platinum.py; the liquors and
 * gases are {@link com.mcremix.fluids.Chemical}s, and the tetroxides' clouds are in {@link ModEntities}.
 */
public class ModPlatinum {
	// ------------------------------------------------------------------------------------------------ the parting

	/** What a crude nugget leaves undissolved, one time in four: its ruthenium, which no acid touches. */
	public static final ItemEntry<Item> BLACK_RESIDUE = item("black_residue");
	/** The residue fused with soda ash and saltpetre: the ruthenium in it now dissolves in water. */
	public static final ItemEntry<Item> FUSED_RESIDUE = item("fused_residue");
	/** What a meteorite's residue leaves, roasted, once its osmium has gone: iridium, as its oxide (0.160.0). */
	public static final ItemEntry<Item> IRIDIUM_OXIDE = item("iridium_oxide");
	/** Ammonium chloroplatinate: the yellow salt ammonium chloride brings out of platinum liquor. */
	public static final ItemEntry<Item> PLATINUM_SALT = item("platinum_salt");
	/** Palladium's pale yellow salt, brought down out of its liquor by ammonia. */
	public static final ItemEntry<Item> PALLADIUM_SALT = item("palladium_salt");
	/** Rhodium chloride, the dark red crystals its liquor boils down to. */
	public static final ItemEntry<Item> RHODIUM_SALT = item("rhodium_salt");

	// ------------------------------------------------------------------------------------------------ the metals

	public static final ItemEntry<Item> PLATINUM_SPONGE = item("platinum_sponge");
	public static final ItemEntry<Item> PALLADIUM_SPONGE = item("palladium_sponge");
	public static final ItemEntry<Item> RHODIUM_SPONGE = item("rhodium_sponge");
	public static final ItemEntry<Item> IRIDIUM_SPONGE = item("iridium_sponge");
	public static final ItemEntry<Item> OSMIUM_POWDER = item("osmium_powder");
	public static final ItemEntry<Item> RUTHENIUM_POWDER = item("ruthenium_powder");

	public static final ItemEntry<Item> PLATINUM_INGOT = item("platinum_ingot");
	public static final BlockEntry<Block> PLATINUM_BLOCK = block("platinum_block", MapColor.METAL, 5f);
	public static final ItemEntry<Item> PALLADIUM_INGOT = item("palladium_ingot");
	public static final BlockEntry<Block> PALLADIUM_BLOCK = block("palladium_block", MapColor.COLOR_LIGHT_GRAY, 4f);
	/** Platinum with a tenth of rhodium: the second wire of a thermocouple. */
	public static final ItemEntry<Item> PLATINUM_RHODIUM_INGOT = item("platinum_rhodium_ingot");

	// ------------------------------------------------------------------------------------------------ their uses

	public static final ItemEntry<Item> PLATINUM_WIRE = item("platinum_wire");
	public static final ItemEntry<Item> PLATINUM_RHODIUM_WIRE = item("platinum_rhodium_wire");
	/** Palladium pressed thin: the heart of a membrane, and what mends a cracked one. */
	public static final ItemEntry<Item> PALLADIUM_FOIL = item("palladium_foil");

	public static final BlockEntry<ThermocoupleBlock> THERMOCOUPLE = REGISTRATE
		.block("thermocouple", ThermocoupleBlock::new)
		.initialProperties(() -> Blocks.LEVER)
		.properties(p -> p.mapColor(MapColor.METAL).sound(SoundType.METAL).strength(0.5f).noOcclusion()
			.pushReaction(PushReaction.DESTROY))
		.simpleItem()
		.register();

	public static final BlockEntityEntry<ThermocoupleBlockEntity> THERMOCOUPLE_BE = REGISTRATE
		.blockEntity("thermocouple", ThermocoupleBlockEntity::new)
		.validBlocks(THERMOCOUPLE)
		.register();

	public static final BlockEntry<PalladiumMembraneBlock> PALLADIUM_MEMBRANE = REGISTRATE
		.block("palladium_membrane", PalladiumMembraneBlock::new)
		.initialProperties(() -> Blocks.IRON_BLOCK)
		.properties(p -> p.mapColor(MapColor.COLOR_GRAY).sound(SoundType.NETHERITE_BLOCK).requiresCorrectToolForDrops()
			.strength(3f, 6f).noOcclusion())
		.simpleItem()
		.register();

	public static final BlockEntityEntry<PalladiumMembraneBlockEntity> PALLADIUM_MEMBRANE_BE = REGISTRATE
		.blockEntity("palladium_membrane", PalladiumMembraneBlockEntity::new)
		.validBlocks(PALLADIUM_MEMBRANE)
		.register();

	private static ItemEntry<Item> item(String id) {
		return REGISTRATE.item(id, Item::new).register();
	}

	private static BlockEntry<Block> block(String id, MapColor colour, float hardness) {
		return REGISTRATE.block(id, Block::new)
			.initialProperties(() -> Blocks.IRON_BLOCK)
			.properties(p -> p.mapColor(colour).requiresCorrectToolForDrops().strength(hardness, 6f)
				.sound(SoundType.METAL))
			.simpleItem()
			.register();
	}

	/** Loads the class, so that its entries are registered in this order. */
	public static void register() {
	}
}
