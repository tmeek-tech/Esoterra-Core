package com.mcremix.registry;

import static com.mcremix.McRemix.REGISTRATE;

import com.tterrag.registrate.util.entry.BlockEntry;
import com.tterrag.registrate.util.entry.ItemEntry;

import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.material.MapColor;

/**
 * Tin and lead (0.45.0, Taran's ask: tin and lead as their real ores, with uses), and what they make: bronze, copper
 * with a quarter as much tin, and tin-lead solder. Their ores are cassiterite and galena ({@link ModOres}); both metals
 * melt Warm, so a campfire under the crucible melts them ({@link com.mcremix.fluids.MoltenMetal}). Bronze makes tools
 * between flint and iron ({@link com.mcremix.metals.BronzeTools}), solder goes into Power Grid's soldered parts, and
 * lead sheet into the lead-acid battery ({@link ModPowerGrid#LEAD_ACID_BATTERY}). Models, textures, recipes, tags and
 * text come from tools/gen_metals.py.
 */
public class ModMetals {
	// ---------------------------------------------------------------------------------------------------- tin

	/** Soft and bright, and it melts over a campfire: what bronze and solder are made with. */
	public static final ItemEntry<Item> TIN_INGOT = ingot("tin_ingot");
	public static final ItemEntry<Item> TIN_NUGGET = ingot("tin_nugget");
	public static final BlockEntry<Block> TIN_BLOCK = block("tin_block", MapColor.METAL, 3f);

	// ---------------------------------------------------------------------------------------------------- lead

	/** Heavy, soft and dull grey, and it melts over a campfire: solder, and the lead-acid battery's plates. */
	public static final ItemEntry<Item> LEAD_INGOT = ingot("lead_ingot");
	public static final ItemEntry<Item> LEAD_NUGGET = ingot("lead_nugget");
	/** Pressed from an ingot: the lead-acid battery's plates are made of it. */
	public static final ItemEntry<Item> LEAD_SHEET = ingot("lead_sheet");
	public static final BlockEntry<Block> LEAD_BLOCK = block("lead_block", MapColor.TERRACOTTA_CYAN, 3f);

	// -------------------------------------------------------------------------------------------------- bronze

	/**
	 * Three copper ingots and one of tin cut up and packed in clay. Fired Hot, they melt together into four bronze
	 * ingots, as a cementation pack's iron soaks up carbon into blister steel: bronze before there is any iron.
	 */
	public static final ItemEntry<Item> BRONZE_MIX = ingot("bronze_mix");
	public static final ItemEntry<Item> BRONZE_INGOT = ingot("bronze_ingot");
	public static final ItemEntry<Item> BRONZE_NUGGET = ingot("bronze_nugget");
	public static final BlockEntry<Block> BRONZE_BLOCK = block("bronze_block", MapColor.TERRACOTTA_ORANGE, 5f);

	// -------------------------------------------------------------------------------------------------- solder

	/** Two parts tin to one of lead, alloyed Warm in the crucible and cast: there is no nugget or block of it. */
	public static final ItemEntry<Item> SOLDER_BAR = ingot("solder_bar");
	/** Drawn from a solder bar on the Coil Winder, four to a bar: what Power Grid's soldered parts take. */
	public static final ItemEntry<Item> SOLDER_WIRE = ingot("solder_wire");

	private static ItemEntry<Item> ingot(String id) {
		return REGISTRATE.item(id, Item::new).register();
	}

	/** Nine ingots of a metal: a pickaxe of stone's rank or better mines it, as an iron block's. */
	private static BlockEntry<Block> block(String id, MapColor colour, float hardness) {
		return REGISTRATE.block(id, Block::new)
			.initialProperties(() -> Blocks.IRON_BLOCK)
			.properties(p -> p.mapColor(colour).requiresCorrectToolForDrops().strength(hardness, 6f)
				.sound(SoundType.METAL))
			.simpleItem()
			.register();
	}

	public static void register() {
	}
}
