package com.mcremix.registry;

import static com.mcremix.McRemix.REGISTRATE;

import com.mcremix.pile.TargetItem;
import com.mcremix.rtg.PoloniumHeaterBlock;
import com.mcremix.rtg.PoloniumHeaterBlockEntity;
import com.mcremix.rtg.PoloniumHeaterItem;
import com.mcremix.rtg.RtgBlock;
import com.mcremix.rtg.RtgBlockEntity;
import com.simibubi.create.api.boiler.BoilerHeater;
import com.tterrag.registrate.util.entry.BlockEntityEntry;
import com.tterrag.registrate.util.entry.BlockEntry;
import com.tterrag.registrate.util.entry.ItemEntry;

import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.material.MapColor;

/**
 * The graphite pile's uses (0.133.0, card 117's pick), on the picks of cards 118 to 128: power and heat with no fuel.
 * <ul>
 * <li><b>Plutonium-238</b> (cards 118, 123): neptunium sealed in aluminium and pushed through a pile takes a neutron
 * and becomes plutonium-238, hot enough to glow; dissolved and parted from what neptunium is left in the separation
 * bank, roasted to its oxide, pressed and sintered into a pellet, the pellet sealed in iridium and packed in graphite
 * is a heat source, as NASA's are made.</li>
 * <li><b>The Radioisotope Generator</b> (cards 119 to 122, 124): lead telluride, doped N with iodine and P with sodium
 * and hot-pressed into legs, coupled in pairs between the heat source and the fins; about 124 W for good, a quarter less
 * for each finned side against anything solid.</li>
 * <li><b>The polonium heater</b> (cards 125 to 127): polonium beads set into a steel drum heat whatever stands on it,
 * Searing while it holds over two beads' worth, falling as its polonium halves every 138 days into lead.</li>
 * </ul>
 * Models, textures, recipes, tags and text come from tools/gen_pile_uses.py and tools/art_pile_uses.py.
 */
public class ModPileUses {
	// ------------------------------------------------------------------------------------------------ plutonium-238

	/** A neptunium button sealed in aluminium, for the pile. */
	public static final ItemEntry<TargetItem> NEPTUNIUM_TARGET = REGISTRATE
		.item("neptunium_target", p -> new TargetItem(p, 3))
		.register();
	public static final ItemEntry<Item> IRRADIATED_NEPTUNIUM_TARGET = item("irradiated_neptunium_target");
	/** Plutonium-238's liquor boiled dry and roasted: a dark olive powder, warm in the hand. */
	public static final ItemEntry<Item> PLUTONIUM_238_OXIDE = item("plutonium_238_oxide");
	/** The oxide pressed into a pellet, to be sintered. */
	public static final ItemEntry<Item> PRESSED_PLUTONIUM_238_PELLET = item("pressed_plutonium_238_pellet");
	/** A sintered pellet of plutonium-238 oxide, glowing red from its own heat. */
	public static final ItemEntry<Item> PLUTONIUM_238_PELLET = item("plutonium_238_pellet");
	/** The pellet sealed in iridium and packed in graphite: what an RTG runs on. */
	public static final ItemEntry<Item> PLUTONIUM_238_HEAT_SOURCE = REGISTRATE
		.item("plutonium_238_heat_source", Item::new)
		.properties(p -> p.stacksTo(16))
		.register();

	// ------------------------------------------------------------------------------------------------ thermocouples

	/** Lead and tellurium fused together in a vacuum: grey crystals with a metal's shine. */
	public static final ItemEntry<Item> LEAD_TELLURIDE = item("lead_telluride");
	/** Lead telluride hot-pressed with a pinch of iodine: its current carried by electrons. */
	public static final ItemEntry<Item> N_TYPE_LEAD_TELLURIDE_LEG = item("n_type_lead_telluride_leg");
	/** Lead telluride hot-pressed with a little sodium: its current carried by holes. */
	public static final ItemEntry<Item> P_TYPE_LEAD_TELLURIDE_LEG = item("p_type_lead_telluride_leg");
	/** An N leg and a P leg joined at their hot ends by a copper strap: heat across them drives a current. */
	public static final ItemEntry<Item> THERMOELECTRIC_COUPLE = item("thermoelectric_couple");

	// ------------------------------------------------------------------------------------------------ the generator

	public static final BlockEntry<RtgBlock> RADIOISOTOPE_GENERATOR = REGISTRATE
		.block("radioisotope_generator", RtgBlock::new)
		.initialProperties(() -> Blocks.IRON_BLOCK)
		.properties(p -> p.mapColor(MapColor.COLOR_GRAY).sound(SoundType.NETHERITE_BLOCK).requiresCorrectToolForDrops()
			.strength(4f, 8f).noOcclusion())
		.addLayer(() -> RenderType::cutout)
		.simpleItem()
		.register();

	public static final BlockEntityEntry<RtgBlockEntity> RTG_BE = REGISTRATE
		.blockEntity("radioisotope_generator", RtgBlockEntity::new)
		.validBlocks(RADIOISOTOPE_GENERATOR)
		.register();

	// ------------------------------------------------------------------------------------------------ the heater

	public static final BlockEntry<PoloniumHeaterBlock> POLONIUM_HEATER = REGISTRATE
		.block("polonium_heater", PoloniumHeaterBlock::new)
		.initialProperties(() -> Blocks.IRON_BLOCK)
		.properties(p -> p.mapColor(MapColor.METAL).sound(SoundType.METAL).requiresCorrectToolForDrops()
			.strength(3f, 6f).lightLevel(PoloniumHeaterBlock::lightLevel))
		.addLayer(() -> RenderType::cutout)
		.onRegister(block -> BoilerHeater.REGISTRY.register(block, PoloniumHeaterBlock::boilerHeat))
		.item(PoloniumHeaterItem::new)
		.build()
		.register();

	public static final BlockEntityEntry<PoloniumHeaterBlockEntity> POLONIUM_HEATER_BE = REGISTRATE
		.blockEntity("polonium_heater", PoloniumHeaterBlockEntity::new)
		.validBlocks(POLONIUM_HEATER)
		.register();

	private static ItemEntry<Item> item(String id) {
		return REGISTRATE.item(id, Item::new).register();
	}

	/** Loads the class, so that its entries are registered in this order. */
	public static void register() {
	}
}
