package com.mcremix.fluids;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

import javax.annotation.Nullable;

import com.mcremix.heat.HeatLevel;
import com.mcremix.registry.ModBlocks;
import com.mcremix.registry.ModEarths;
import com.mcremix.registry.ModFluids;
import com.mcremix.registry.ModHardMetals;
import com.mcremix.registry.ModPegmatites;
import com.mcremix.registry.ModRareEarths;
import com.mcremix.registry.ModItems;
import com.mcremix.registry.ModMetals;
import com.mcremix.registry.ModOldMetals;
import com.mcremix.registry.ModRefinery;
import com.mcremix.registry.ModUranium;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.fluids.FluidStack;

/**
 * The metals the crucible melts, each a fluid at its real melting heat: tin, lead, solder and bismuth Warm; zinc,
 * aluminium, antimony, magnesium, calcium, strontium and barium Hot; copper, gold, silver, brass, bronze and pig iron
 * Searing; iron, steel and netherite Blazing. Amounts go by the measure most mods with molten metal use: 90 mB an
 * ingot, 10 a nugget, 810 a block. Spilled, a metal runs like slow lava and sets into rough metal that mines back into
 * ingots and nuggets. New metals go at the end.
 */
public enum MoltenMetal {
	IRON("iron", HeatLevel.BLAZING, 1850, 0xFFFFCF73, 15, MapColor.METAL,
		() -> Items.IRON_INGOT, () -> Items.IRON_NUGGET, () -> Items.IRON_BLOCK),
	GOLD("gold", HeatLevel.SEARING, 1400, 0xFFFBC544, 15, MapColor.GOLD,
		() -> Items.GOLD_INGOT, () -> Items.GOLD_NUGGET, () -> Items.GOLD_BLOCK),
	COPPER("copper", HeatLevel.SEARING, 1450, 0xFFEE774E, 15, MapColor.COLOR_ORANGE,
		() -> Items.COPPER_INGOT, () -> AllItems.COPPER_NUGGET.get(), () -> Items.COPPER_BLOCK),
	/** Zinc melts at only 420 °C, so it pours as a silvery liquid with barely a glow. */
	ZINC("zinc", HeatLevel.HOT, 773, 0xFFBAC5D4, 7, MapColor.GLOW_LICHEN,
		() -> AllItems.ZINC_INGOT.get(), () -> AllItems.ZINC_NUGGET.get(), () -> AllBlocks.ZINC_BLOCK.get().asItem()),
	BRASS("brass", HeatLevel.SEARING, 1350, 0xFFF8C260, 15, MapColor.TERRACOTTA_YELLOW,
		() -> AllItems.BRASS_INGOT.get(), () -> AllItems.BRASS_NUGGET.get(), () -> AllBlocks.BRASS_BLOCK.get().asItem()),
	STEEL("steel", HeatLevel.BLAZING, 1800, 0xFFFFE6BC, 15, MapColor.COLOR_GRAY,
		() -> ModItems.STEEL_INGOT.get(), () -> ModItems.STEEL_NUGGET.get(), () -> ModBlocks.STEEL_BLOCK.get().asItem()),
	/** There is no netherite nugget: what is short of an ingot is lost when netherite sets. */
	NETHERITE("netherite", HeatLevel.BLAZING, 2000, 0xFF624248, 15, MapColor.COLOR_BLACK,
		() -> Items.NETHERITE_INGOT, null, () -> Items.NETHERITE_BLOCK),
	/** Aluminium melts at 660 °C, Hot like zinc, and pours bright and silvery with only a dull glow. */
	ALUMINIUM("aluminium", HeatLevel.HOT, 933, 0xFFBDBFC2, 9, MapColor.CLAY,
		() -> ModItems.ALUMINIUM_INGOT.get(), () -> ModItems.ALUMINIUM_NUGGET.get(),
		() -> ModBlocks.ALUMINIUM_BLOCK.get().asItem()),
	/** Tin melts at 232 °C (0.45.0): a campfire under the crucible melts it, and it pours bright with no glow to speak of. */
	TIN("tin", HeatLevel.WARM, 550, 0xFFE4E6E2, 3, MapColor.METAL,
		() -> ModMetals.TIN_INGOT.get(), () -> ModMetals.TIN_NUGGET.get(), () -> ModMetals.TIN_BLOCK.get().asItem()),
	/** Lead melts at 327 °C, Warm like tin, and pours a dull blue-grey. */
	LEAD("lead", HeatLevel.WARM, 650, 0xFF878C9E, 4, MapColor.TERRACOTTA_CYAN,
		() -> ModMetals.LEAD_INGOT.get(), () -> ModMetals.LEAD_NUGGET.get(), () -> ModMetals.LEAD_BLOCK.get().asItem()),
	/** Bronze, copper with a quarter as much tin, melts a little below copper: Searing, as brass does. */
	BRONZE("bronze", HeatLevel.SEARING, 1400, 0xFFCA7436, 15, MapColor.TERRACOTTA_ORANGE,
		() -> ModMetals.BRONZE_INGOT.get(), () -> ModMetals.BRONZE_NUGGET.get(),
		() -> ModMetals.BRONZE_BLOCK.get().asItem()),
	/**
	 * Solder, two parts tin to one of lead, melts lower than either, at 183 °C. It casts into bars, and there is no nugget
	 * or block of it: a block mold fills with nine bars, and what is short of a bar is lost when it sets.
	 */
	SOLDER("solder", HeatLevel.WARM, 500, 0xFFA4A8AD, 3, MapColor.METAL,
		() -> ModMetals.SOLDER_BAR.get(), null, null),
	/**
	 * Pig iron, the blast furnace's iron (0.53.0), four parts in a hundred carbon: it melts at 1,150 °C, well under iron,
	 * so it is Searing and a fed blaze burner melts it again. It casts into Pig Iron ingots, with no nugget or block,
	 * and a Bessemer converter blows the carbon out of it, into steel.
	 */
	PIG_IRON("pig_iron", HeatLevel.SEARING, 1423, 0xFFF99A47, 15, MapColor.COLOR_GRAY,
		() -> ModItems.PIG_IRON.get(), null, null),
	// the old metals (0.121.0, the element goal's first stage)
	/** Silver melts at 962 °C, a little under gold: Searing, and it pours a brilliant white. A cupel wins it from lead. */
	SILVER("silver", HeatLevel.SEARING, 1300, 0xFFFDE3CC, 15, MapColor.METAL,
		() -> ModOldMetals.SILVER_INGOT.get(), () -> ModOldMetals.SILVER_NUGGET.get(),
		() -> ModOldMetals.SILVER_BLOCK.get().asItem()),
	/** Antimony melts at 631 °C, Hot like aluminium: a bright bluish silver with a dull glow. Iron frees it from stibnite. */
	ANTIMONY("antimony", HeatLevel.HOT, 950, 0xFFACB2C0, 8, MapColor.COLOR_LIGHT_GRAY,
		() -> ModOldMetals.ANTIMONY_INGOT.get(), () -> ModOldMetals.ANTIMONY_NUGGET.get(),
		() -> ModOldMetals.ANTIMONY_BLOCK.get().asItem()),
	/**
	 * Bismuth melts at 271 °C, Warm like tin: a pinkish silver under a skin that shows every colour. Left to set slowly
	 * in a basin, it grows into a stair-stepped crystal.
	 */
	BISMUTH("bismuth", HeatLevel.WARM, 600, 0xFFB3A4B0, 3, MapColor.COLOR_PINK,
		() -> ModOldMetals.BISMUTH_INGOT.get(), () -> ModOldMetals.BISMUTH_NUGGET.get(),
		() -> ModOldMetals.BISMUTH_BLOCK.get().asItem()),
	// the earths (0.122.0, the element goal's second stage): each split out of its molten chloride by an Electrolyser,
	// Hot, as Humphry Davy first freed them by current in 1808
	/** Magnesium melts at 650 °C, Hot like aluminium: a bright silver melt under a grey skin, which burns if it can. */
	MAGNESIUM("magnesium", HeatLevel.HOT, 950, 0xFFCACDD1, 9, MapColor.METAL,
		() -> ModEarths.MAGNESIUM_INGOT.get(), () -> ModEarths.MAGNESIUM_NUGGET.get(),
		() -> ModEarths.MAGNESIUM_BLOCK.get().asItem()),
	/** Calcium melts at 842 °C, still Hot: a pale silver melt with a chalky white skin of its oxide. */
	CALCIUM("calcium", HeatLevel.HOT, 1140, 0xFFCAC8C2, 10, MapColor.QUARTZ,
		() -> ModEarths.CALCIUM_INGOT.get(), () -> ModEarths.CALCIUM_NUGGET.get(),
		() -> ModEarths.CALCIUM_BLOCK.get().asItem()),
	/** Strontium melts at 777 °C, Hot: a silver melt that skins over pale yellow. */
	STRONTIUM("strontium", HeatLevel.HOT, 1070, 0xFFCCC8B9, 10, MapColor.SAND,
		() -> ModEarths.STRONTIUM_INGOT.get(), () -> ModEarths.STRONTIUM_NUGGET.get(),
		() -> ModEarths.STRONTIUM_BLOCK.get().asItem()),
	/** Barium melts at 727 °C, Hot: a silver melt with a faint gold cast, skinning over a dull grey. */
	BARIUM("barium", HeatLevel.HOT, 1020, 0xFFBEBAAE, 9, MapColor.COLOR_LIGHT_GRAY,
		() -> ModEarths.BARIUM_INGOT.get(), () -> ModEarths.BARIUM_NUGGET.get(),
		() -> ModEarths.BARIUM_BLOCK.get().asItem()),
	// the refinery leftovers (0.124.0, the element goal's fourth stage): four metals won out of other metals' liquors,
	// all melting Warm, none near a glow
	/**
	 * Gallium melts at 30 °C, in the hand: a bright bluish mirror, plated out of the Bayer process's spent liquor by an
	 * Electrolyser. Running through aluminium, it crumbles it ({@link FluidHeat#crumbles}).
	 */
	GALLIUM("gallium", HeatLevel.WARM, 320, 0xFFC2C9D2, 0, MapColor.METAL,
		() -> ModRefinery.GALLIUM_INGOT.get(), () -> ModRefinery.GALLIUM_NUGGET.get(),
		() -> ModRefinery.GALLIUM_BLOCK.get().asItem()),
	/** Cadmium melts at 321 °C, Warm: a plain bluish silver under a little brown oxide. */
	CADMIUM("cadmium", HeatLevel.WARM, 620, 0xFFB6B9BD, 2, MapColor.COLOR_LIGHT_GRAY,
		() -> ModRefinery.CADMIUM_INGOT.get(), () -> ModRefinery.CADMIUM_NUGGET.get(),
		() -> ModRefinery.CADMIUM_BLOCK.get().asItem()),
	/** Indium melts at 157 °C, Warm: the whitest of them, under a film that only just colours. */
	INDIUM("indium", HeatLevel.WARM, 450, 0xFFCCCFD6, 0, MapColor.QUARTZ,
		() -> ModRefinery.INDIUM_INGOT.get(), () -> ModRefinery.INDIUM_NUGGET.get(),
		() -> ModRefinery.INDIUM_BLOCK.get().asItem()),
	/** Thallium melts at 304 °C, Warm: a dull grey melt that skins over dark at once. */
	THALLIUM("thallium", HeatLevel.WARM, 600, 0xFF8E9198, 2, MapColor.COLOR_GRAY,
		() -> ModRefinery.THALLIUM_INGOT.get(), () -> ModRefinery.THALLIUM_NUGGET.get(),
		() -> ModRefinery.THALLIUM_BLOCK.get().asItem()),
	/**
	 * Nickel melts at 1,455 °C, Blazing like iron (0.127.0): pellets laid down out of nickel carbonyl, cast into ingots
	 * and blocks. A pale, warm white-hot.
	 */
	NICKEL("nickel", HeatLevel.BLAZING, 1750, 0xFFFFDFB2, 15, MapColor.METAL,
		() -> ModHardMetals.NICKEL_INGOT.get(), () -> ModHardMetals.NICKEL_NUGGET.get(),
		() -> ModHardMetals.NICKEL_BLOCK.get().asItem()),
	/**
	 * Nichrome, four parts nickel to one of chromium (0.127.0), melts at about 1,400 °C: cast into ingots for heater
	 * wire, so it has no nugget or block.
	 */
	NICHROME("nichrome", HeatLevel.BLAZING, 1700, 0xFFFFD39B, 15, MapColor.METAL,
		() -> ModHardMetals.NICHROME_INGOT.get(), null, null),
	/**
	 * Lithium (0.128.0) melts at 181 °C, Warm: the lightest metal, a bright silver that skins over grey as the air
	 * takes it. Meeting water it fizzes away into lithium hydroxide rather than setting
	 * ({@link com.mcremix.pegmatites.LithiumFizz}).
	 */
	LITHIUM("lithium", HeatLevel.WARM, 480, 0xFFC1C2C5, 0, MapColor.METAL,
		() -> ModPegmatites.LITHIUM_INGOT.get(), () -> ModPegmatites.LITHIUM_NUGGET.get(),
		() -> ModPegmatites.LITHIUM_BLOCK.get().asItem()),
	/**
	 * Lanthanum (0.129.0) melts at 920 °C, Hot: the Electrolyser's melt of its oxide, a soft silver that tarnishes
	 * grey in the air. It is also what frees samarium, europium, thulium and ytterbium from their oxides.
	 */
	LANTHANUM("lanthanum", HeatLevel.HOT, 1193, 0xFFC2C2C4, 10, MapColor.METAL,
		() -> ModRareEarths.LANTHANUM_INGOT.get(), () -> ModRareEarths.LANTHANUM_NUGGET.get(),
		() -> ModRareEarths.LANTHANUM_BLOCK.get().asItem()),
	/** Cerium (0.129.0) melts at 795 °C, Hot: an iron-grey that sparks when scratched, the flint in a lighter. */
	CERIUM("cerium", HeatLevel.HOT, 1068, 0xFFC0BBB1, 9, MapColor.METAL,
		() -> ModRareEarths.CERIUM_INGOT.get(), () -> ModRareEarths.CERIUM_NUGGET.get(),
		() -> ModRareEarths.CERIUM_BLOCK.get().asItem()),
	/** Praseodymium (0.129.0) melts at 935 °C, Hot: silvery, and green where its skin of oxide grows. */
	PRASEODYMIUM("praseodymium", HeatLevel.HOT, 1208, 0xFFC1C3B6, 10, MapColor.METAL,
		() -> ModRareEarths.PRASEODYMIUM_INGOT.get(), () -> ModRareEarths.PRASEODYMIUM_NUGGET.get(),
		() -> ModRareEarths.PRASEODYMIUM_BLOCK.get().asItem()),
	/** Neodymium (0.129.0) melts at 1,024 °C, still just Hot: bright silver going faintly violet-grey in air. */
	NEODYMIUM("neodymium", HeatLevel.HOT, 1297, 0xFFC5C0C6, 11, MapColor.METAL,
		() -> ModRareEarths.NEODYMIUM_INGOT.get(), () -> ModRareEarths.NEODYMIUM_NUGGET.get(),
		() -> ModRareEarths.NEODYMIUM_BLOCK.get().asItem()),
	/**
	 * Uranium (0.131.0) melts at 1,132 °C, Searing: it glows as copper does, under a dark skin of the oxide it burns to
	 * in air, and casts into ingots, nuggets and blocks of the densest metal most players will ever hold.
	 */
	URANIUM("uranium", HeatLevel.SEARING, 1440, 0xFFE8925C, 13, MapColor.COLOR_GRAY,
		() -> ModUranium.URANIUM_INGOT.get(), () -> ModUranium.URANIUM_NUGGET.get(),
		() -> ModUranium.URANIUM_BLOCK.get().asItem());

	public static final int INGOT = 90;
	public static final int NUGGET = 10;
	public static final int BLOCK = 810;
	/** A source block of molten metal, as of any fluid. */
	public static final int SOURCE = 1000;

	public final String id;
	public final HeatLevel heat;
	/** In kelvin, for other mods that read fluid temperatures; {@link FluidHeat} reads the tags first. */
	public final int temperature;
	/**
	 * The colour its molten texture averages (each metal's is drawn in its own colours, tools/gen_molten.py): what is
	 * seen from inside it, and a mold's bar as it fills.
	 */
	public final int tint;
	public final int light;
	public final MapColor mapColor;
	private final Supplier<Item> ingot;
	@Nullable
	private final Supplier<Item> nugget;
	@Nullable
	private final Supplier<Item> block;

	MoltenMetal(String id, HeatLevel heat, int temperature, int tint, int light, MapColor mapColor, Supplier<Item> ingot,
		@Nullable Supplier<Item> nugget, @Nullable Supplier<Item> block) {
		this.id = id;
		this.heat = heat;
		this.temperature = temperature;
		this.tint = tint;
		this.light = light;
		this.mapColor = mapColor;
		this.ingot = ingot;
		this.nugget = nugget;
		this.block = block;
	}

	public Item ingot() {
		return ingot.get();
	}

	@Nullable
	public Item nugget() {
		return nugget == null ? null : nugget.get();
	}

	/** The metal's block, or null for one that has none (solder). */
	@Nullable
	public Item block() {
		return block == null ? null : block.get();
	}

	public Fluid fluid() {
		return ModFluids.molten(this).source().get();
	}

	public FluidStack stack(int amount) {
		return new FluidStack(fluid(), amount);
	}

	/** The metal a fluid is, or null for anything else. */
	@Nullable
	public static MoltenMetal of(Fluid fluid) {
		for (MoltenMetal metal : values())
			if (ModFluids.molten(metal).source().get().isSame(fluid))
				return metal;
		return null;
	}

	@Nullable
	public static MoltenMetal of(FluidStack stack) {
		return stack.isEmpty() ? null : of(stack.getFluid());
	}

	@Nullable
	public static MoltenMetal byId(String id) {
		for (MoltenMetal metal : values())
			if (metal.id.equals(id))
				return metal;
		return null;
	}

	/** Ingots and nuggets holding as much metal as {@code amount} mB, rounded down to a nugget. */
	public List<ItemStack> asItems(int amount) {
		List<ItemStack> out = new ArrayList<>();
		int ingots = amount / INGOT;
		int nuggets = nugget == null ? 0 : (amount % INGOT) / NUGGET;
		while (ingots > 0) {
			int n = Math.min(64, ingots);
			out.add(new ItemStack(ingot(), n));
			ingots -= n;
		}
		if (nuggets > 0)
			out.add(new ItemStack(nugget(), nuggets));
		return out;
	}
}
