package com.mcremix.registry;

import static com.mcremix.McRemix.REGISTRATE;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.tterrag.registrate.util.entry.ItemEntry;

import net.minecraft.world.item.Item;

/**
 * What the goal of collecting every element adds to hold them by (0.120.0, Taran, 2026-12-10: the modpack's goal is to
 * collect every element on the periodic table, ticked off in the quest book's Periodic Table chapter by holding any
 * pure form of each, {@link com.mcremix.element.HoldsElementTrigger}). Gases are the one kind nothing could hold, so
 * each gets a Sealed Ampoule: a millibucket of it in a glass bottle drawn shut by the Pressurizer turned to seal, as it
 * fills a neon bulb, tinted the colour the gas glows in a discharge tube (chlorine its own yellow-green). An ampoule
 * is in its element's tag, so its tooltip draws the element's Bohr model. Models, textures, recipes and text come
 * from tools/gen_elements.py and tools/art_elements.py.
 */
public class ModElements {
	/**
	 * The gases sealed in ampoules, by their fluids' names: helium's are the helium-3 the moon's dust gives off and,
	 * since 0.131.0, the helium bubbling out of uraninite as acid eats it; radon's keeps its radon (card 99).
	 */
	public static final List<String> GASES = List.of("hydrogen", "helium_3", "nitrogen", "oxygen", "neon", "chlorine",
		"argon", "krypton", "xenon", "helium", "radon");

	private static final Map<String, ItemEntry<Item>> AMPOULES = new LinkedHashMap<>();

	static {
		for (String gas : GASES)
			AMPOULES.put(gas, REGISTRATE.item(gas + "_ampoule", Item::new).register());
	}

	/** Each gas's ampoule, by the gas's fluid name, in {@link #GASES}' order. */
	public static Map<String, ItemEntry<Item>> ampoules() {
		return Collections.unmodifiableMap(AMPOULES);
	}

	public static void register() {}
}
