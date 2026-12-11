package com.mcremix.client;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.mcremix.McRemix;
import com.mcremix.machines.MachineTiers;
import com.simibubi.create.foundation.block.connected.AllCTTypes;
import com.simibubi.create.foundation.block.connected.CTSpriteShiftEntry;
import com.simibubi.create.foundation.block.connected.CTSpriteShifter;


/**
 * Connected textures, as Create's casings use: only read on the client, through the suppliers the blocks register
 * with.
 */
public class ModSpriteShifts {
	public static final CTSpriteShiftEntry STEEL_CASING = CTSpriteShifter.getCT(AllCTTypes.OMNIDIRECTIONAL,
		McRemix.asResource("block/steel_casing"), McRemix.asResource("block/steel_casing_connected"));
	public static final CTSpriteShiftEntry ALUMINIUM_CASING = CTSpriteShifter.getCT(AllCTTypes.OMNIDIRECTIONAL,
		McRemix.asResource("block/aluminium_casing"), McRemix.asResource("block/aluminium_casing_connected"));
	public static final CTSpriteShiftEntry TITANIUM_CASING = CTSpriteShifter.getCT(AllCTTypes.OMNIDIRECTIONAL,
		McRemix.asResource("block/titanium_casing"), McRemix.asResource("block/titanium_casing_connected"));

	public static final CTSpriteShiftEntry IRON_CASING = CTSpriteShifter.getCT(AllCTTypes.OMNIDIRECTIONAL,
		McRemix.asResource("block/iron_casing"), McRemix.asResource("block/iron_casing_connected"));

	/**
	 * A formed steel column's sides and top, fresh and rusted, joined up across the column by Create's RECTANGLE
	 * connected textures (Taran, 0.36.0): each sheet is drawn by tools/gen_column.py.
	 */
	public static final List<CTSpriteShiftEntry> STEEL_COLUMN = column("steel", "", "exposed_");
	/** A formed aluminium column's, bare, frosted and frozen (tools/gen_air_art.py). */
	public static final List<CTSpriteShiftEntry> ALUMINIUM_COLUMN = column("aluminium", "", "frosted_", "frozen_");

	/**
	 * The sodium-sulfur battery's side and top, joined up across the battery as Power Grid's Battery's are
	 * (tools/gen_powergrid.py).
	 */
	public static final List<CTSpriteShiftEntry> SODIUM_SULFUR_BATTERY = List.of(
		CTSpriteShifter.getCT(AllCTTypes.RECTANGLE, McRemix.asResource("block/sodium_sulfur_battery_side"),
			McRemix.asResource("block/sodium_sulfur_battery_side_connected")),
		CTSpriteShifter.getCT(AllCTTypes.RECTANGLE, McRemix.asResource("block/sodium_sulfur_battery_top"),
			McRemix.asResource("block/sodium_sulfur_battery_top_connected")));

	/** The lead-acid battery's side and top, joined up the same way (tools/gen_metals.py). */
	public static final List<CTSpriteShiftEntry> LEAD_ACID_BATTERY = List.of(
		CTSpriteShifter.getCT(AllCTTypes.RECTANGLE, McRemix.asResource("block/lead_acid_battery_side"),
			McRemix.asResource("block/lead_acid_battery_side_connected")),
		CTSpriteShifter.getCT(AllCTTypes.RECTANGLE, McRemix.asResource("block/lead_acid_battery_top"),
			McRemix.asResource("block/lead_acid_battery_top_connected")));

	/** The lithium battery's side and top (0.128.0), joined up the same way (tools/art_pegmatites.py). */
	public static final List<CTSpriteShiftEntry> LITHIUM_BATTERY = List.of(
		CTSpriteShifter.getCT(AllCTTypes.RECTANGLE, McRemix.asResource("block/lithium_battery_side"),
			McRemix.asResource("block/lithium_battery_side_connected")),
		CTSpriteShifter.getCT(AllCTTypes.RECTANGLE, McRemix.asResource("block/lithium_battery_top"),
			McRemix.asResource("block/lithium_battery_top_connected")));

	/** A column section's side and top in each of its looks, the first look's side first. */
	private static List<CTSpriteShiftEntry> column(String metal, String... looks) {
		List<CTSpriteShiftEntry> shifts = new ArrayList<>();
		for (String look : looks)
			for (String face : List.of("", "_top")) {
				String texture = "block/" + look + metal + "_column_section" + face;
				shifts.add(CTSpriteShifter.getCT(AllCTTypes.RECTANGLE, McRemix.asResource(texture),
					McRemix.asResource(texture + "_connected")));
			}
		return List.copyOf(shifts);
	}

	/** For each tint of titanium (MachineTiers#look): titanium's casing in it, joined up as Create's casings are. */
	private static final Map<String, CTSpriteShiftEntry> TITANIUM_CASINGS = new HashMap<>();

	static {
		for (String look : MachineTiers.looks())
			if (look.endsWith("titanium"))
				TITANIUM_CASINGS.put(look, CTSpriteShifter.getCT(AllCTTypes.OMNIDIRECTIONAL,
					McRemix.asResource("block/" + look + "_casing"),
					McRemix.asResource("block/" + look + "_casing_connected")));
	}

	/** Titanium's casing in this tint's look (titanium, gold_tinted_titanium and so on), joined up. */
	public static CTSpriteShiftEntry titaniumCasing(String look) {
		return TITANIUM_CASINGS.get(look);
	}

	/**
	 * The slotted sides of a small encased cog in a casing Create has none of, joining up with the cog beside it as
	 * Create's do: one for the sides that join along a column, one for a row.
	 */
	public static CTSpriteShiftEntry encasedCogSide(String casing, boolean vertical) {
		String side = "block/" + casing + "_encased_cogwheel_side";
		return CTSpriteShifter.getCT(vertical ? AllCTTypes.VERTICAL : AllCTTypes.HORIZONTAL, McRemix.asResource(side),
			McRemix.asResource(side + "_connected"));
	}
}
