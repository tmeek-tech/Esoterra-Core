package com.mcremix.registry;

import static com.mcremix.McRemix.REGISTRATE;

import com.mcremix.gaslamp.GasLampBlock;
import com.mcremix.gaslamp.GasLampBlockEntity;
import com.mcremix.magnets.FieldMagnetBlock;
import com.mcremix.magnets.FieldMagnetBlockEntity;
import com.mcremix.magnets.MagnetKind;
import com.mcremix.superconductor.CableTerminationBlock;
import com.mcremix.superconductor.CableTerminationBlockEntity;
import com.mcremix.superconductor.SuperconductingCableBlock;
import com.simibubi.create.content.processing.sequenced.SequencedAssemblyItem;
import com.tterrag.registrate.util.entry.BlockEntityEntry;
import com.tterrag.registrate.util.entry.BlockEntry;
import com.tterrag.registrate.util.entry.ItemEntry;

import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.material.MapColor;

/**
 * What stage 8's elements are for (0.130.0, card 76's pick), on the picks of cards 79 to 89.
 * <ul>
 * <li><b>Field magnets</b> ({@link FieldMagnetBlock}): neodymium-iron-boron, the same with dysprosium, and
 * samarium-cobalt, set round a Power Grid rotor in place of its windings. Each is cast, crumbled by hydrogen, pressed,
 * sintered in the Sintering Clamp, and magnetized by the Electromagnet at a strong current (card 81).</li>
 * <li><b>Superconducting cable</b> ({@link SuperconductingCableBlock}): tapes of YBCO, yttrium's 1-2-3 ceramic, fired
 * Hot in oxygen onto nickel tape under silver, wound and sealed in a vacuum in aluminium (card 85); kept cold by liquid
 * nitrogen fed to its {@link CableTerminationBlock}s, which become one point of the circuit while it is.</li>
 * <li><b>The Gas Lamp</b> ({@link GasLampBlock}) and its <b>gas mantle</b>: a stocking soaked in thorium and a pinch
 * of cerium, which burns away to the glowing ash that lit the streets for fifty years (cards 86 to 88).</li>
 * </ul>
 * Models, textures, recipes, tags and text come from tools/gen_rare_earth_uses.py and tools/art_rare_earth_uses.py.
 */
public class ModRareEarthUses {
	// ------------------------------------------------------------------------------------------------ the magnets

	/** Neodymium, iron and boron melted together at Blazing and cast thin on a cold wheel: brittle flakes. */
	public static final ItemEntry<Item> NEODYMIUM_MAGNET_ALLOY = item("neodymium_magnet_alloy");
	/** The same with dysprosium in place of some of the neodymium. */
	public static final ItemEntry<Item> NEODYMIUM_DYSPROSIUM_MAGNET_ALLOY = item("neodymium_dysprosium_magnet_alloy");
	/** Samarium and cobalt, with a little iron, copper and zirconium. */
	public static final ItemEntry<Item> SAMARIUM_COBALT_MAGNET_ALLOY = item("samarium_cobalt_magnet_alloy");
	/** The flakes after hydrogen has soaked into them and burst them into a fine powder. */
	public static final ItemEntry<Item> NEODYMIUM_MAGNET_POWDER = item("neodymium_magnet_powder");
	public static final ItemEntry<Item> NEODYMIUM_DYSPROSIUM_MAGNET_POWDER = item("neodymium_dysprosium_magnet_powder");
	public static final ItemEntry<Item> SAMARIUM_COBALT_MAGNET_POWDER = item("samarium_cobalt_magnet_powder");
	/** The powder pressed into a block, to be sintered. */
	public static final ItemEntry<Item> PRESSED_NEODYMIUM_MAGNET = item("pressed_neodymium_magnet");
	public static final ItemEntry<Item> PRESSED_NEODYMIUM_DYSPROSIUM_MAGNET = item("pressed_neodymium_dysprosium_magnet");
	public static final ItemEntry<Item> PRESSED_SAMARIUM_COBALT_MAGNET = item("pressed_samarium_cobalt_magnet");

	public static final BlockEntry<FieldMagnetBlock> NEODYMIUM_FIELD_MAGNET = magnet("neodymium_field_magnet",
		MagnetKind.NEODYMIUM);
	public static final BlockEntry<FieldMagnetBlock> NEODYMIUM_DYSPROSIUM_FIELD_MAGNET = magnet(
		"neodymium_dysprosium_field_magnet", MagnetKind.NEODYMIUM_DYSPROSIUM);
	public static final BlockEntry<FieldMagnetBlock> SAMARIUM_COBALT_FIELD_MAGNET = magnet(
		"samarium_cobalt_field_magnet", MagnetKind.SAMARIUM_COBALT);

	public static final BlockEntityEntry<FieldMagnetBlockEntity> FIELD_MAGNET_BE = REGISTRATE
		.blockEntity("field_magnet", FieldMagnetBlockEntity::new)
		.validBlocks(NEODYMIUM_FIELD_MAGNET, NEODYMIUM_DYSPROSIUM_FIELD_MAGNET, SAMARIUM_COBALT_FIELD_MAGNET)
		.register();

	// ------------------------------------------------------------------------------------------------ the cable

	/** Yttrium's oxide, boiled out of the bank's yttrium liquor. */
	public static final ItemEntry<Item> YTTRIA = item("yttria");
	/** Witherite, made of barium sulfide and soda ash. */
	public static final ItemEntry<Item> BARIUM_CARBONATE = item("barium_carbonate");
	/** Black copper oxide, copper fired in air. */
	public static final ItemEntry<Item> COPPER_OXIDE = item("copper_oxide");
	/** One of yttria, two of barium carbonate and three of copper oxide, ground together. */
	public static final ItemEntry<Item> YBCO_BLEND = item("ybco_blend");
	/** Yttrium barium copper oxide, YBa2Cu3O7: a black ceramic that loses all resistance below 93 K. */
	public static final ItemEntry<Item> YBCO = item("ybco");
	public static final ItemEntry<SequencedAssemblyItem> INCOMPLETE_SUPERCONDUCTING_TAPE = REGISTRATE
		.item("incomplete_superconducting_tape", SequencedAssemblyItem::new)
		.register();
	/** A nickel tape with YBCO laid on it under a skin of silver. */
	public static final ItemEntry<Item> SUPERCONDUCTING_TAPE = item("superconducting_tape");
	/** Tapes wound round a copper former: the cable before its jacket. */
	public static final ItemEntry<Item> SUPERCONDUCTING_CABLE_CORE = item("superconducting_cable_core");

	public static final BlockEntry<SuperconductingCableBlock> SUPERCONDUCTING_CABLE = REGISTRATE
		.block("superconducting_cable", SuperconductingCableBlock::new)
		.initialProperties(() -> Blocks.IRON_BLOCK)
		.properties(p -> p.mapColor(MapColor.METAL).sound(SoundType.METAL).strength(2f, 6f).noOcclusion())
		.addLayer(() -> RenderType::cutout)
		.simpleItem()
		.register();

	public static final BlockEntry<CableTerminationBlock> CABLE_TERMINATION = REGISTRATE
		.block("cable_termination", CableTerminationBlock::new)
		.initialProperties(() -> Blocks.IRON_BLOCK)
		.properties(p -> p.mapColor(MapColor.METAL).sound(SoundType.METAL).requiresCorrectToolForDrops()
			.strength(3f, 6f).noOcclusion())
		.addLayer(() -> RenderType::cutout)
		.simpleItem()
		.register();

	public static final BlockEntityEntry<CableTerminationBlockEntity> CABLE_TERMINATION_BE = REGISTRATE
		.blockEntity("cable_termination", CableTerminationBlockEntity::new)
		.validBlocks(CABLE_TERMINATION)
		.register();

	// ------------------------------------------------------------------------------------------------ the gas lamp

	/** A knitted cotton stocking, the mantle before it is soaked. */
	public static final ItemEntry<Item> MANTLE_STOCKING = item("mantle_stocking");
	/** A stocking soaked in thorium and cerium nitrates and dried: a Welsbach mantle, not yet burnt off. */
	public static final ItemEntry<Item> GAS_MANTLE = item("gas_mantle");

	public static final BlockEntry<GasLampBlock> GAS_LAMP = REGISTRATE
		.block("gas_lamp", GasLampBlock::new)
		.initialProperties(() -> Blocks.LANTERN)
		.properties(p -> p.mapColor(MapColor.METAL).sound(SoundType.LANTERN).strength(3.5f).noOcclusion()
			.lightLevel(GasLampBlock::light))
		.addLayer(() -> RenderType::cutout)
		.simpleItem()
		.register();

	public static final BlockEntityEntry<GasLampBlockEntity> GAS_LAMP_BE = REGISTRATE
		.blockEntity("gas_lamp", GasLampBlockEntity::new)
		.validBlocks(GAS_LAMP)
		.register();

	private static ItemEntry<Item> item(String id) {
		return REGISTRATE.item(id, Item::new).register();
	}

	private static BlockEntry<FieldMagnetBlock> magnet(String id, MagnetKind kind) {
		return REGISTRATE.block(id, p -> new FieldMagnetBlock(p, kind))
			.initialProperties(() -> Blocks.IRON_BLOCK)
			.properties(p -> p.mapColor(MapColor.METAL).sound(SoundType.METAL).requiresCorrectToolForDrops()
				.strength(3f, 6f))
			.simpleItem()
			.register();
	}

	/** Loads the class, so that its entries are registered in this order. */
	public static void register() {
	}
}
