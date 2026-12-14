package com.mcremix.registry;

import static com.mcremix.McRemix.REGISTRATE;

import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;

import com.mcremix.drilling.DrillBits;
import com.mcremix.electrolysis.CarbonElectrodeItem;
import com.mcremix.item.FuelItem;
import com.mcremix.item.IronBloomItem;
import com.mcremix.item.ParaffinWaxItem;
import com.mcremix.item.SlagItem;
import com.mcremix.lab.FlaskItem;
import com.mcremix.sawing.SawBlades;
import com.tterrag.registrate.util.entry.ItemEntry;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;

public class ModItems {

	/** Coal fired Hot in a kiln. Burns Searing. */
	public static final ItemEntry<FuelItem> COAL_COKE = REGISTRATE.item("coal_coke", p -> new FuelItem(p, 3200))
		.register();

	public static final ItemEntry<IronBloomItem> IRON_BLOOM = REGISTRATE.item("iron_bloom", IronBloomItem::new)
		.properties(p -> p.stacksTo(16).rarity(Rarity.UNCOMMON))
		.register();

	public static final ItemEntry<SlagItem> SLAG = REGISTRATE.item("slag", SlagItem::new)
		.register();

	/**
	 * Iron ingots packed in coal coke and sealed in clay, as in a cementation furnace's chest. Fired at Searing, the iron
	 * soaks up carbon from the coke and comes out as blister steel.
	 */
	public static final ItemEntry<Item> CEMENTATION_PACK = REGISTRATE.item("cementation_pack", Item::new)
		.register();

	/** Iron that has soaked up carbon from coal coke: brittle and blistered until a Mechanical Press beats it out. */
	public static final ItemEntry<Item> BLISTER_STEEL = REGISTRATE.item("blister_steel", Item::new)
		.register();

	public static final ItemEntry<Item> STEEL_INGOT = REGISTRATE.item("steel_ingot", Item::new)
		.register();

	/** Molten pig iron cast in a sand mold (0.53.0): the blast furnace's iron, too hard and brittle to work cold. */
	public static final ItemEntry<Item> PIG_IRON = REGISTRATE.item("pig_iron", Item::new)
		.register();

	/**
	 * Carbon black (0.142.0): the soft grey soot a hot blast stove cracks out of methane or fuel gas, shut, as the
	 * thermal black process made it. Tyres take it to wear longer, and it is a black dye.
	 */
	public static final ItemEntry<Item> CARBON_BLACK = REGISTRATE.item("carbon_black", Item::new)
		.register();

	public static final ItemEntry<Item> STEEL_NUGGET = REGISTRATE.item("steel_nugget", Item::new)
		.register();

	public static final ItemEntry<Item> STEEL_SHEET = REGISTRATE.item("steel_sheet", Item::new)
		.register();

	/**
	 * The first plastic: phenol set hard with formaldehyde under a press over a heated basin, as Baekeland first made it.
	 * Only ever an ingredient, never a material parts are made of.
	 */
	public static final ItemEntry<Item> BAKELITE = REGISTRATE.item("bakelite", Item::new)
		.register();

	/** Four copper nuggets drawn into a mesh: the catalyst methanol runs over to become formaldehyde. */
	public static final ItemEntry<Item> COPPER_MESH = REGISTRATE.item("copper_mesh", Item::new)
		.register();

	/** White flakes that grow in carbolic oil left to stand cool. */
	public static final ItemEntry<Item> NAPHTHALENE = REGISTRATE.item("naphthalene", Item::new)
		.register();

	/**
	 * A stoppered glass flask that carries up to a bucket of one liquid, any amount of it, from glass to glass, and
	 * stands in a lab bench as its block (ModBlocks.FLASK).
	 */
	public static final ItemEntry<FlaskItem> FLASK = REGISTRATE.item("flask", p -> new FlaskItem(ModBlocks.FLASK.get(), p))
		.register();

	/**
	 * Bitumen boiled down over Searing heat, as in a refinery's coker drums: a second coke, which does whatever Coal Coke
	 * does (the {@code esoterra_core:coke} tag). Burns Searing in a beehive oven; a Furnace's own fire stops at Hot.
	 */
	public static final ItemEntry<FuelItem> PETROLEUM_COKE = REGISTRATE.item("petroleum_coke", p -> new FuelItem(p, 3200))
		.register();

	/** Settled out of heavy oil left to stand cool: does whatever honeycomb does, and makes candles. */
	public static final ItemEntry<ParaffinWaxItem> PARAFFIN_WAX = REGISTRATE.item("paraffin_wax", ParaffinWaxItem::new)
		.register();

	/** Kelp burnt in the Furnace: the old source of soda, washed out with water. */
	public static final ItemEntry<Item> KELP_ASH = REGISTRATE.item("kelp_ash", Item::new)
		.register();

	/** Sodium carbonate, washed out of kelp ash or left when CO2 springs phenol; made into caustic soda with lime. */
	public static final ItemEntry<Item> SODA_ASH = REGISTRATE.item("soda_ash", Item::new)
		.register();

	/** Limestone or chalk burnt Searing in the Furnace, its CO2 driven off into the Furnace's tank. */
	public static final ItemEntry<Item> QUICKLIME = REGISTRATE.item("quicklime", Item::new)
		.register();

	/** Quicklime washed with water. */
	public static final ItemEntry<Item> SLAKED_LIME = REGISTRATE.item("slaked_lime", Item::new)
		.register();

	/** What slaked lime becomes when it makes caustic soda of soda ash; it burns back into quicklime. */
	public static final ItemEntry<Item> CHALK = REGISTRATE.item("chalk", Item::new)
		.register();

	/** Aluminium's ore: red-brown pebbles washed out of red sand with a fan. */
	public static final ItemEntry<Item> BAUXITE = REGISTRATE.item("bauxite", Item::new)
		.register();

	/** Settled out of bauxite liquor as it cools: a damp white powder, fired into alumina. */
	public static final ItemEntry<Item> ALUMINIUM_HYDROXIDE = REGISTRATE.item("aluminium_hydroxide", Item::new)
		.register();

	/** Aluminium oxide, fired from aluminium hydroxide: the white powder electrolysis turns into aluminium. */
	public static final ItemEntry<Item> ALUMINA = REGISTRATE.item("alumina", Item::new)
		.register();

	/** What is left when bauxite dissolves: iron-red sludge, fired into red mud bricks. */
	public static final ItemEntry<Item> RED_MUD = REGISTRATE.item("red_mud", Item::new)
		.register();

	/** Red mud fired in the Furnace; four make a block of red mud bricks. */
	public static final ItemEntry<Item> RED_MUD_BRICK = REGISTRATE.item("red_mud_brick", Item::new)
		.register();

	/** Two coal coke bound with coal tar by a press: soft and sticky until the Furnace bakes it. */
	public static final ItemEntry<Item> UNBAKED_CARBON_ELECTRODE = REGISTRATE.item("unbaked_carbon_electrode", Item::new)
		.register();

	/** Baked hard: what an Electrolyser passes its current through, burning away as it works. */
	public static final ItemEntry<CarbonElectrodeItem> CARBON_ELECTRODE = REGISTRATE
		.item("carbon_electrode", CarbonElectrodeItem::new)
		.properties(p -> p.stacksTo(16))
		.register();

	public static final ItemEntry<Item> ALUMINIUM_INGOT = REGISTRATE.item("aluminium_ingot", Item::new)
		.register();

	public static final ItemEntry<Item> ALUMINIUM_NUGGET = REGISTRATE.item("aluminium_nugget", Item::new)
		.register();

	public static final ItemEntry<Item> ALUMINIUM_SHEET = REGISTRATE.item("aluminium_sheet", Item::new)
		.register();

	/** Seven clay balls shaped into a pot, to fire in the Furnace into a crucible. */
	public static final ItemEntry<Item> UNFIRED_CRUCIBLE = REGISTRATE.item("unfired_crucible", Item::new)
		.register();

	/** Ethylene squeezed in steel sets into these: milky, translucent and waxy. Pressed into bushings. */
	public static final ItemEntry<Item> POLYETHYLENE_PELLETS = REGISTRATE.item("polyethylene_pellets", Item::new)
		.register();

	/**
	 * A waxy plastic sleeve for a shaft to turn in, pressed from polyethylene pellets over a heated basin. Aluminium and
	 * titanium friction points take one, as the item tag esoterra_core:polyethylene.
	 */
	public static final ItemEntry<Item> POLYETHYLENE_BUSHING = REGISTRATE.item("polyethylene_bushing", Item::new)
		.register();

	/** Vinyl chloride set into PVC: a fine white powder, pressed into sheets. */
	public static final ItemEntry<Item> PVC_RESIN = REGISTRATE.item("pvc_resin", Item::new)
		.register();

	/** Pressed from PVC resin; three in a row make eight PVC pipes. */
	public static final ItemEntry<Item> PVC_SHEET = REGISTRATE.item("pvc_sheet", Item::new)
		.register();

	/**
	 * Titanium's ore: red-black grains of titanium dioxide, left behind when an electromagnet pulls the magnetite out of
	 * black sand. Pressed with coal coke into briquettes for the Steel Furnace.
	 */
	public static final ItemEntry<Item> RUTILE = REGISTRATE.item("rutile", Item::new)
		.register();

	/**
	 * Rutile and coal coke bound with coal tar by a press. Chlorine run over it in a Steel Furnace at Blazing comes off
	 * as titanium tetrachloride, the coke taking the rutile's oxygen, and it wears away as the chlorine takes it.
	 */
	public static final ItemEntry<Item> RUTILE_BRIQUETTE = REGISTRATE.item("rutile_briquette", Item::new)
		.register();

	/**
	 * Boiled out of salt water in a heated basin. The crucible melts it, an Electrolyser splits the melt into sodium and
	 * chlorine, and the vat that makes titanium gives it back.
	 */
	public static final ItemEntry<Item> SALT = REGISTRATE.item("salt", Item::new)
		.register();

	/** Titanium as sodium leaves it: a grey, porous lump, melted into ingots by an electric arc. */
	public static final ItemEntry<Item> TITANIUM_SPONGE = REGISTRATE.item("titanium_sponge", Item::new)
		.register();

	public static final ItemEntry<Item> TITANIUM_INGOT = REGISTRATE.item("titanium_ingot", Item::new)
		.register();

	public static final ItemEntry<Item> TITANIUM_NUGGET = REGISTRATE.item("titanium_nugget", Item::new)
		.register();

	public static final ItemEntry<Item> TITANIUM_SHEET = REGISTRATE.item("titanium_sheet", Item::new)
		.register();

	/**
	 * What burnt titanium crumbles into: the whitest of powders. It goes back through the chain as rutile does, and is
	 * a white dye.
	 */
	public static final ItemEntry<Item> TITANIUM_DIOXIDE = REGISTRATE.item("titanium_dioxide", Item::new)
		.register();
	/**
	 * Drill bits and saw blades, fitted to any Mechanical Drill or Saw by using them on it ({@link
	 * com.mcremix.machines.Fittings}); a new drill or saw comes with iron ones.
	 */
	public static final Map<DrillBits, ItemEntry<Item>> DRILL_BITS = bits();
	public static final Map<SawBlades, ItemEntry<Item>> SAW_BLADES = blades();

	private static Map<DrillBits, ItemEntry<Item>> bits() {
		Map<DrillBits, ItemEntry<Item>> map = new EnumMap<>(DrillBits.class);
		for (DrillBits bits : DrillBits.values())
			map.put(bits, REGISTRATE.item(bits.itemName(), Item::new).register());
		return Collections.unmodifiableMap(map);
	}

	private static Map<SawBlades, ItemEntry<Item>> blades() {
		Map<SawBlades, ItemEntry<Item>> map = new EnumMap<>(SawBlades.class);
		for (SawBlades blades : SawBlades.values())
			map.put(blades, REGISTRATE.item(blades.itemName(), Item::new).register());
		return Collections.unmodifiableMap(map);
	}

	public static void register() {}
}
