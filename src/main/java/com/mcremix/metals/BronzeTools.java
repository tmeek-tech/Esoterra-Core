package com.mcremix.metals;

import static com.mcremix.McRemix.REGISTRATE;

import java.util.List;

import com.mcremix.McRemix;
import com.mcremix.flint.FlintTools;
import com.mcremix.registry.ModMetals;
import com.mcremix.registry.ModTags;
import com.tterrag.registrate.util.entry.ItemEntry;

import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.HoeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraftforge.common.ForgeTier;
import net.minecraftforge.common.TierSortingRegistry;

/**
 * Bronze tools (0.45.0, the bronze card's pick): the step between flint and iron. Bronze is fired Hot from copper and
 * tin ({@link ModMetals#BRONZE_MIX}), so it comes before there is iron, which wants Searing; since 0.92.0 the copper and
 * tin are cast, melted in a crucible and poured by a hand crank of stone, no iron needed. Its tools mine what flint
 * does, as fast, but last three times as long, and there is a sword where flint has only a knife. What wants an iron
 * pickaxe (gold quartz, diamonds) still does.
 */
public final class BronzeTools {
	public static final int USES = 200;
	public static final float SPEED = 6f;
	/** Half a point (a quarter of a heart) short of iron's: the sword hits 5.5 to iron's 6. */
	public static final float ATTACK = 1.5f;

	/**
	 * Ranked after flint and before iron, so it mines whatever flint and stone did and nothing iron's rank is needed for.
	 * Nothing needs bronze in particular: its tag, {@code esoterra_core:needs_bronze_tool}, is empty unless a pack fills it.
	 * Mended on an anvil with bronze ingots.
	 */
	public static final Tier BRONZE = TierSortingRegistry.registerTier(
		new ForgeTier(1, USES, SPEED, ATTACK, 12, ModTags.Blocks.NEEDS_BRONZE_TOOL,
			() -> Ingredient.of(ModMetals.BRONZE_INGOT.get())),
		McRemix.asResource("bronze"), List.of(FlintTools.FLINT), List.of(Tiers.IRON));

	// iron's attack numbers, on bronze's lower bonus
	public static final ItemEntry<PickaxeItem> PICKAXE = REGISTRATE
		.item("bronze_pickaxe", p -> new PickaxeItem(BRONZE, 1, -2.8f, p))
		.register();
	public static final ItemEntry<AxeItem> AXE = REGISTRATE
		.item("bronze_axe", p -> new AxeItem(BRONZE, 6f, -3.1f, p))
		.register();
	public static final ItemEntry<ShovelItem> SHOVEL = REGISTRATE
		.item("bronze_shovel", p -> new ShovelItem(BRONZE, 1.5f, -3f, p))
		.register();
	public static final ItemEntry<HoeItem> HOE = REGISTRATE
		.item("bronze_hoe", p -> new HoeItem(BRONZE, -2, -1f, p))
		.register();
	public static final ItemEntry<SwordItem> SWORD = REGISTRATE
		.item("bronze_sword", p -> new SwordItem(BRONZE, 3, -2.4f, p))
		.register();

	private BronzeTools() {}

	public static List<ItemEntry<? extends Item>> tools() {
		return List.of(PICKAXE, AXE, SHOVEL, HOE, SWORD);
	}

	public static void register() {}
}
