package com.mcremix.registry;

import java.util.EnumMap;
import java.util.Map;

import com.mcremix.McRemix;
import com.mcremix.kinetics.KineticMaterial;

import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.material.Fluid;

public class ModTags {
	public static class Blocks {
		public static final TagKey<Block> HEAT_WARM = tag("heat_sources/warm");
		public static final TagKey<Block> HEAT_HOT = tag("heat_sources/hot");
		public static final TagKey<Block> HEAT_SEARING = tag("heat_sources/searing");
		public static final TagKey<Block> HEAT_BLAZING = tag("heat_sources/blazing");
		/** Electric heaters, read by their temperature instead of a fixed level. */
		public static final TagKey<Block> HEAT_ELECTRIC = tag("heat_sources/electric");

		/**
		 * What a kinetic block from another mod, Create's included, is made of, for its limits (see
		 * {@link com.mcremix.kinetics.KineticMaterials}). This mod's own parts know their material.
		 */
		private static final Map<KineticMaterial, TagKey<Block>> MATERIALS = new EnumMap<>(KineticMaterial.class);

		static {
			for (KineticMaterial material : KineticMaterial.values())
				MATERIALS.put(material, tag("kinetic_material/" + material.prefix));
		}

		public static TagKey<Block> material(KineticMaterial material) {
			return MATERIALS.get(material);
		}

		/**
		 * Kinetic blocks that hold shafts and cogs whatever their kind, supports as players know them (see
		 * {@link com.mcremix.kinetics.FrictionPoints}). Its old name, {@code esoterra_core:friction_points}, is part of it, so
		 * packs that used that still work.
		 */
		public static final TagKey<Block> FRICTION_POINTS = tag("supports");
		/** Kinetic blocks that pass rotation on but hold nothing: sources, belts, gauges. */
		public static final TagKey<Block> HOLDS_NO_SHAFTS = tag("holds_no_shafts");
		/** Furnaces that no longer cook; kilns and campfires do their jobs. */
		public static final TagKey<Block> COLD_FURNACES = tag("cold_furnaces");
		/** Blocks an iron bloom can be struck on: the vanilla anvils and the stone anvils. */
		public static final TagKey<Block> BLOOM_ANVILS = tag("bloom_anvils");
		/** Blocks flint can be knapped on (see {@link com.mcremix.flint.Knapping}): natural stone and cobblestone. */
		public static final TagKey<Block> KNAPPING_STONES = tag("knapping_stones");
		/**
		 * What loose flint lies on in caves near the surface (0.108.0, {@link com.mcremix.flint.LooseFlintFeature}):
		 * natural rock and ground, Create's stones, Esoterra: Depths' cave rock and ore, never anything built.
		 */
		public static final TagKey<Block> LOOSE_FLINT_GROUND = tag("loose_flint_ground");
		/** Blocks only flint tools or better mine for drops: none, unless a pack adds some. */
		public static final TagKey<Block> NEEDS_FLINT_TOOL = tag("needs_flint_tool");
		/** Blocks only bronze tools or better mine for drops: none, unless a pack adds some. */
		public static final TagKey<Block> NEEDS_BRONZE_TOOL = tag("needs_bronze_tool");
		/** Blocks only an axe makes headway on (see {@link com.mcremix.flint.LogsNeedAnAxe}): every log. */
		public static final TagKey<Block> NEEDS_AN_AXE = tag("needs_an_axe");
		/**
		 * Blocks that give off ultraviolet by themselves, all round them, where they stand and in a hand (0.161.0,
		 * {@code client/uv/UvBlooms}): Esoterra: Depths' Blacklight Cap. A pack can add more.
		 */
		public static final TagKey<Block> GIVES_ULTRAVIOLET = tag("gives_ultraviolet");
		/**
		 * Uranium's rock that is no ore of this mod's, on which autunite grows in caves as it does round this mod's veins
		 * (0.161.0, {@code ores/AutuniteCrusts}): Esoterra: Depths' pitchblende and gummite.
		 */
		public static final TagKey<Block> AUTUNITE_GROWS_ON = tag("autunite_grows_on");
		/** Logs a tree tap goes into, latex dripping from them while their tree lives (0.48.0). */
		public static final TagKey<Block> LATEX_LOGS = tag("latex_logs");
		/**
		 * What the Nether's quartz veins cut through (0.91.0, {@link com.mcremix.ores.NetherQuartzVeins}): netherrack
		 * alone, so the basalt deltas' basalt and blackstone, nylium, soul sand and soul soil stay whole.
		 */
		public static final TagKey<Block> NETHER_QUARTZ_VEIN_HOST = tag("nether_quartz_vein_host");
		/**
		 * What a ruined village's houses have been stripped of, about half of it gone (see
		 * {@link com.mcremix.village.Collapse}): beds, chests, barrels and workstations. Bells are left.
		 */
		public static final TagKey<Block> RUIN_SALVAGE = tag("ruin_salvage");

		/**
		 * The hottest fluid a pipe, pump or tank can hold, by its material (see {@link com.mcremix.fluids.FluidHeat}).
		 * Anything holding fluid that is in none of these carries any heat.
		 */
		public static final TagKey<Block> FLUID_CEILING_COLD = tag("fluid_ceiling/cold");
		public static final TagKey<Block> FLUID_CEILING_WARM = tag("fluid_ceiling/warm");
		public static final TagKey<Block> FLUID_CEILING_HOT = tag("fluid_ceiling/hot");
		public static final TagKey<Block> FLUID_CEILING_SEARING = tag("fluid_ceiling/searing");
		/** Pipes, pumps and tanks that crack carrying something cryogenic: steel, iron and PVC (stage 4). */
		public static final TagKey<Block> CRACKS_IN_COLD = tag("cracks_in_cold");

		private static TagKey<Block> tag(String path) {
			return TagKey.create(Registries.BLOCK, McRemix.asResource(path));
		}
	}

	/** How hot a fluid is, on the heat scale. A fluid in none of these is rated by its temperature. */
	public static class Fluids {
		public static final TagKey<Fluid> HEAT_WARM = tag("heat/warm");
		public static final TagKey<Fluid> HEAT_HOT = tag("heat/hot");
		public static final TagKey<Fluid> HEAT_SEARING = tag("heat/searing");
		public static final TagKey<Fluid> HEAT_BLAZING = tag("heat/blazing");
		/** So cold it cracks steel, iron and PVC: liquid air and liquid nitrogen (stage 4). */
		public static final TagKey<Fluid> CRYOGENIC = tag("cryogenic");
		/** Eats glass (0.116.0): hydrofluoric acid. See {@link com.mcremix.fluids.Etching}. */
		public static final TagKey<Fluid> ETCHES_GLASS = tag("etches_glass");
		/** Sets aluminium alight (0.123.0): bromine. See {@link com.mcremix.fluids.FluidHeat#attacks}. */
		public static final TagKey<Fluid> BURNS_ALUMINIUM = tag("burns_aluminium");
		/** Crumbles aluminium (0.124.0): liquid gallium. See {@link com.mcremix.fluids.FluidHeat#crumbles}. */
		public static final TagKey<Fluid> CRUMBLES_ALUMINIUM = tag("crumbles_aluminium");
		/**
		 * Eats every pipe, pump and tank but nickel's (0.127.0, card 55's pick): fluorine. See
		 * {@link com.mcremix.fluids.FluidHeat#attacks}.
		 */
		public static final TagKey<Fluid> EATS_METAL = tag("eats_metal");

		private static TagKey<Fluid> tag(String path) {
			return TagKey.create(Registries.FLUID, McRemix.asResource(path));
		}
	}

	public static class Items {
		public static final TagKey<Item> FUEL_WARM = tag("kiln_fuel/warm");
		public static final TagKey<Item> FUEL_HOT = tag("kiln_fuel/hot");
		public static final TagKey<Item> FUEL_SEARING = tag("kiln_fuel/searing");
		/** What goes off as a vapour when a basin makes it, set into crystals only by a coil condenser (0.123.0): iodine. */
		public static final TagKey<Item> SUBLIMES = tag("sublimes");
		/** What sublimes as a metal's grey vapour rather than iodine's violet (0.129.0): the four rare earths that do. */
		public static final TagKey<Item> METAL_VAPOUR = tag("metal_vapour");
		/** Polyethylene, which aluminium and titanium friction points are made with: the polyethylene bushing. */
		public static final TagKey<Item> POLYETHYLENE = tag("polyethylene");
		/** What lights a Furnace or Steel Furnace by hand or from a deployer: flint and steel, a fire charge. */
		public static final TagKey<Item> FURNACE_LIGHTERS = tag("furnace_lighters");
		/** What a player rubs on a campfire or Furnace to light it, slowly, before flint and steel: sticks (0.85.0). */
		public static final TagKey<Item> FIRE_STICKS = tag("fire_sticks");
		/** Coal Coke and petroleum coke: what a blast furnace burns (0.53.0), and the cementation pack's carbon. */
		public static final TagKey<Item> COKE = tag("coke");
		/** What fluxes a blast furnace's ore, so its slag runs (0.53.0): limestone, calcite, chalk, quicklime. */
		public static final TagKey<Item> BLAST_FURNACE_FLUX = tag("blast_furnace_flux");
		/**
		 * Planks of the woods with a chest, trapped chest and crafting table of their own (wood/, 0.67.0): all vanilla's
		 * but oak, whose are vanilla's. Planks of one of them all alike make that wood's, not vanilla's.
		 */
		public static final TagKey<Item> PLANKS_WITH_OWN_CHESTS = tag("planks_with_own_chests");
		/**
		 * The planks of the woods with a barrel of their own (0.75.0): every one but spruce, whose is vanilla's. Planks
		 * and slabs of one of them all alike make that wood's barrel, not vanilla's.
		 */
		public static final TagKey<Item> PLANKS_WITH_OWN_BARRELS = tag("planks_with_own_barrels");
		/** Every wood's chest, vanilla's oak one among them: what goes in an off-roader's trunk (0.81.0). */
		public static final TagKey<Item> WOODEN_CHESTS = tag("wooden_chests");
		/** Every wood's barrel, vanilla's spruce one among them: what Create's postboxes accept. */
		public static final TagKey<Item> WOODEN_BARRELS = tag("wooden_barrels");
		/** Every wood's crafting table, vanilla's oak one among them: what Create's recipes that take one accept. */
		public static final TagKey<Item> CRAFTING_TABLES = tag("crafting_tables");
		/** Items stripped from village chest loot. */
		public static final TagKey<Item> VILLAGE_CONTRABAND = tag("village_contraband");
		/** Platinum nuggets, washed out of red sand, which make the platinum gauze (stage 4). */
		public static final TagKey<Item> PLATINUM_NUGGETS = TagKey.create(Registries.ITEM,
			new net.minecraft.resources.ResourceLocation("forge", "nuggets/platinum"));

		private static TagKey<Item> tag(String path) {
			return TagKey.create(Registries.ITEM, McRemix.asResource(path));
		}
	}
}
