package com.mcremix.registry;

import static com.mcremix.McRemix.REGISTRATE;

import com.tterrag.registrate.util.entry.ItemEntry;

import net.minecraft.world.item.Item;

/**
 * Salts and air (0.123.0), the third stage of the goal of collecting every element (design/periodic-table.md, stage 3):
 * bromine and iodine, the halogens the sea leaves in what it is boiled or grown into, and krypton and xenon, the last
 * gases of the air.
 * <ul>
 * <li><b>Bromine</b> comes out of bittern: chlorine stirred through it in a vat takes the bromide's place and frees the
 * bromine, and the orange liquor boiled in a still at Warm gives it off first, at 59 °C, as it was first won in 1826.
 * What is left is spent bittern, which still makes magnesium. Bromine is a liquid, the {@code Chemical.BROMINE}
 * fluid: spilt, it fumes away as a choking red-brown cloud, and aluminium carrying it burns.</li>
 * <li><b>Iodine</b> comes out of kelp: kelp ash soaked in water gives kelp liquor, and the liquor heated with sulfuric
 * acid in a basin gives off violet iodine vapour, which a coil condenser beside the basin sets into crystals
 * ({@link com.mcremix.lab.Sublimation}).</li>
 * <li><b>Krypton</b> and <b>xenon</b> boil well above oxygen, so they gather in the air column's bottom as crude krypton,
 * drawn off under it, and an air column of its own splits that ({@code com.mcremix.column.Column}); each is sealed in
 * its ampoule ({@link ModElements}).</li>
 * </ul>
 * Models, textures, recipes, tags and text come from tools/gen_halogens.py.
 */
public class ModHalogens {
	/** Iodine: blue-black scales with a metallic shine, which give off a violet vapour as they warm. */
	public static final ItemEntry<Item> IODINE = REGISTRATE.item("iodine", Item::new).register();

	public static void register() {}
}
