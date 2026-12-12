package com.mcremix.gametest;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import com.mcremix.McRemix;
import com.mcremix.element.BohrModel;
import com.mcremix.element.Element;
import com.mcremix.element.Element.Category;
import com.mcremix.element.Elements;
import com.mcremix.element.HoldsElementTrigger;
import com.mcremix.element.PeriodicTable;
import com.mcremix.fluids.Chemical;
import com.mcremix.fluids.MoltenMetal;
import com.mcremix.formula.StructuralFormula;
import com.mcremix.lab.FlaskItem;
import com.mcremix.pressurizer.VacuumSealingRecipe;
import com.mcremix.registry.ModElements;
import com.mcremix.registry.ModFluids;
import com.mcremix.registry.ModItems;
import com.mcremix.registry.ModSilicon;

import com.mojang.authlib.GameProfile;

import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Elements on their own and their Bohr models (Taran, 0.118.0): the table holds all 118 in order, each with the
 * electrons its number brings, shell by shell; the tags say which items and fluids are each one, and the index the
 * tooltips read follows them, buckets and filled flasks included; and every model fits its tooltip, holds every
 * electron and never draws two over each other as they go round. Since 0.120.0 every gas is sealed in an ampoule, and
 * every element has a hidden advancement earned by holding it, which the quest book's Periodic Table waits on.
 */
@GameTestHolder(McRemix.ID)
@PrefixGameTestTemplate(false)
public class ElementTests {
	@GameTest(template = GT.PLATFORM)
	public static void theTableHoldsEveryElementInOrder(GameTestHelper h) {
		List<Element> all = PeriodicTable.all();
		h.assertTrue(all.size() == 118, "the table should hold 118 elements, it holds " + all.size());
		Set<String> symbols = new HashSet<>(), ids = new HashSet<>();
		for (int i = 0; i < all.size(); i++) {
			Element e = all.get(i);
			h.assertTrue(e.number() == i + 1, e.symbol() + " should be number " + (i + 1));
			h.assertTrue(symbols.add(e.symbol()) && ids.add(e.id()), e.symbol() + " is in the table twice");
			h.assertTrue(PeriodicTable.bySymbol(e.symbol()) == e && PeriodicTable.byId(e.id()) == e && PeriodicTable.get(
				e.number()) == e, e.symbol() + " should be found by its symbol, name and number");
			int electrons = e.shells().stream().mapToInt(Integer::intValue).sum();
			h.assertTrue(electrons == e.number(), e.symbol() + "'s shells hold " + electrons + " electrons, not " + e.number());
			h.assertTrue(e.shells().stream().allMatch(n -> n > 0), e.symbol() + " has an empty shell: " + e.shells());
			// no shell holds more than 2n² electrons, and the outermost never more than eight, but for palladium
			// (2 8 18 18), the one element that leaves its row's shell empty: its shells are one fewer than its row
			boolean palladium = e.symbol().equals("Pd");
			for (int k = 0; k < e.shells().size(); k++)
				h.assertTrue(e.shells().get(k) <= 2 * (k + 1) * (k + 1), e.symbol() + "'s shell " + (k + 1) + " is overfull");
			h.assertTrue(e.valence() <= 8 || palladium, e.symbol() + " has " + e.valence() + " electrons in its outer shell");
			h.assertTrue(e.shells().size() == e.period() - (palladium ? 1 : 0),
				e.symbol() + " has " + e.shells().size() + " shells in period " + e.period());
			h.assertTrue((e.colour() >>> 24) == 0xFF, e.symbol() + "'s colour should be opaque");
			h.assertTrue(e.group() >= 0 && e.group() <= 18, e.symbol() + " is in group " + e.group());
			boolean fBlock = e.number() >= 57 && e.number() <= 71 || e.number() >= 89 && e.number() <= 103;
			h.assertTrue((e.group() == 0) == fBlock, e.symbol() + " should sit " + (fBlock ? "under the table" : "in it"));
			h.assertTrue((e.category() == Category.LANTHANIDE || e.category() == Category.ACTINIDE) == fBlock,
				e.symbol() + " is a " + e.category());
		}
		Map<String, String> shells = Map.of("H", "[1]", "C", "[2, 4]", "Fe", "[2, 8, 14, 2]", "Cu", "[2, 8, 18, 1]", "Pd",
			"[2, 8, 18, 18]", "Au", "[2, 8, 18, 32, 18, 1]", "U", "[2, 8, 18, 32, 21, 9, 2]", "Lr",
			"[2, 8, 18, 32, 32, 8, 3]", "Og", "[2, 8, 18, 32, 32, 18, 8]");
		shells.forEach((symbol, expected) -> h.assertTrue(PeriodicTable.bySymbol(symbol).shells().toString().equals(expected),
			symbol + "'s shells should be " + expected + ", not " + PeriodicTable.bySymbol(symbol).shells()));
		Map<String, Integer> groups = Map.of("H", 1, "Na", 1, "Fe", 8, "Cu", 11, "Au", 11, "Hf", 4, "Rn", 18, "Rf", 4,
			"Og", 18, "Al", 13);
		groups.forEach((symbol, group) -> h.assertTrue(PeriodicTable.bySymbol(symbol).group() == group,
			symbol + " should be in group " + group + ", not " + PeriodicTable.bySymbol(symbol).group()));
		h.assertTrue(PeriodicTable.byId("aluminium") != null && PeriodicTable.byId("sulfur") != null
			&& PeriodicTable.byId("caesium") != null, "the mod spells aluminium, sulfur and caesium as it always has");
		Set<String> pairs = all.stream().filter(Element::diatomic).map(Element::symbol).collect(Collectors.toSet());
		h.assertTrue(pairs.equals(Set.of("H", "N", "O", "F", "Cl", "Br", "I")), "the diatomic elements are " + pairs);
		Map.of("H", 1, "N", 3, "O", 2, "F", 1, "Cl", 1, "Br", 1, "I", 1).forEach((symbol, bonds) -> h.assertTrue(
			PeriodicTable.bySymbol(symbol).bondOrder() == bonds, symbol + "₂ should share " + bonds + " pairs"));
		h.succeed();
	}

	/** Every colour stands out on a tooltip's dark ground, and the formulas draw each element in the same one. */
	@GameTest(template = GT.PLATFORM)
	public static void elementColoursStandOutOnATooltip(GameTestHelper h) {
		for (Element e : PeriodicTable.all()) {
			int c = e.colour();
			double r = (c >> 16 & 0xFF) / 255.0, g = (c >> 8 & 0xFF) / 255.0, b = (c & 0xFF) / 255.0;
			double lightness = (Math.max(r, Math.max(g, b)) + Math.min(r, Math.min(g, b))) / 2;
			double luminance = 0.2126 * r + 0.7152 * g + 0.0722 * b;
			h.assertTrue(lightness >= 0.5 && luminance >= 0.4,
				e.symbol() + "'s colour " + Integer.toHexString(c) + " is too dark for a tooltip");
			h.assertTrue(StructuralFormula.COLOURS.get(e.symbol()) == c, e.symbol() + " should be drawn alike everywhere");
		}
		// the colours the formulas drew before every element had one
		Map.of("C", 0xFF909090, "O", 0xFFFF4A4A, "Cu", 0xFFE08A48, "Au", 0xFFFFD123, "H", 0xFFFFFFFF).forEach(
			(symbol, colour) -> h.assertTrue(PeriodicTable.bySymbol(symbol).colour() == colour, symbol + " changed colour"));
		h.succeed();
	}

	@GameTest(template = GT.PLATFORM)
	public static void everyElementHasAName(GameTestHelper h) {
		Language lang = Language.getInstance();
		for (Element e : PeriodicTable.all()) {
			h.assertTrue(lang.has(e.descriptionId()), "the lang file should name " + e.id());
			String name = lang.getOrDefault(e.descriptionId());
			h.assertTrue(name.equalsIgnoreCase(e.id()) && Character.isUpperCase(name.charAt(0)),
				e.id() + " is named " + name);
		}
		h.assertTrue(lang.getOrDefault("tooltip." + McRemix.ID + ".element").equals("%s · %s"),
			"the caption under a model should be the name and the atomic number");
		h.succeed();
	}

	/** What the tags make each thing, as the tooltips read it. */
	@GameTest(template = GT.PLATFORM)
	public static void elementsOnTheirOwnAreTagged(GameTestHelper h) {
		Elements.Index index = Elements.index();
		Map<Item, String> items = new java.util.LinkedHashMap<>();
		items.put(Items.IRON_INGOT, "Fe");
		items.put(Items.IRON_BLOCK, "Fe");
		items.put(Items.GOLD_NUGGET, "Au");
		items.put(Items.DIAMOND, "C");
		items.put(Items.COPPER_INGOT, "Cu");
		items.put(Items.OXIDIZED_COPPER, "Cu");
		items.put(Items.WAXED_WEATHERED_COPPER, "Cu");
		items.put(ModSilicon.N_TYPE_WAFER.get(), "Si");
		items.put(ModSilicon.P_TYPE_DIE.get(), "Si");
		items.put(ModSilicon.N_TYPE_DIE.get(), "Si");
		items.put(ModSilicon.P_TYPE_BOULE.get(), "Si");
		items.put(ModSilicon.RED_PHOSPHORUS.get(), "P");
		items.put(ModFluids.chemical(Chemical.MOLTEN_SODIUM).bucket().get(), "Na");
		items.put(ModFluids.chemical(Chemical.LIQUID_HYDROGEN).bucket().get(), "H");
		items.put(ModFluids.chemical(Chemical.MOLTEN_SULFUR).bucket().get(), "S");
		items.put(ModFluids.molten(MoltenMetal.IRON).bucket().get(), "Fe");
		items.put(ModFluids.molten(MoltenMetal.ALUMINIUM).bucket().get(), "Al");
		Map.of("aluminium_sheet", "Al", "titanium_ingot", "Ti", "titanium_sponge", "Ti", "tin_ingot", "Sn", "tin_block",
			"Sn", "lead_sheet", "Pb", "lead_nugget", "Pb", "native_copper", "Cu", "platinum_gauze", "Pt", "sulfur", "S")
			.forEach((id, symbol) -> items.put(item(McRemix.ID, id), symbol));
		Map.of("zinc_nugget", "Zn", "copper_sheet", "Cu", "golden_sheet", "Au", "iron_sheet", "Fe")
			.forEach((id, symbol) -> items.put(item("create", id), symbol));
		// the old metals (0.121.0): grey arsenic, silver, antimony and bismuth in every form, and mercury's bucket
		Map.of("arsenic", "As", "silver_nugget", "Ag", "silver_block", "Ag", "antimony_ingot", "Sb", "bismuth_crystal",
			"Bi", "native_bismuth", "Bi", "bismuth_block", "Bi").forEach((id, symbol) -> items.put(item(McRemix.ID, id),
				symbol));
		items.put(ModFluids.chemical(Chemical.MERCURY).bucket().get(), "Hg");
		items.put(ModFluids.molten(MoltenMetal.SILVER).bucket().get(), "Ag");
		// the light metals (0.122.0): magnesium, calcium, strontium and barium in every form, potassium's bucket, boron's
		// powder and beryllium's pebbles
		Map.of("magnesium_ingot", "Mg", "magnesium_block", "Mg", "calcium_nugget", "Ca", "strontium_ingot", "Sr",
			"barium_block", "Ba", "boron", "B", "beryllium_pebbles", "Be").forEach((id, symbol) -> items.put(
				item(McRemix.ID, id), symbol));
		items.put(ModFluids.chemical(Chemical.MOLTEN_POTASSIUM).bucket().get(), "K");
		items.put(ModFluids.molten(MoltenMetal.BARIUM).bucket().get(), "Ba");
		// the halogens and the heavy noble gases (0.123.0): iodine's crystals, bromine's bucket, krypton's and xenon's
		// ampoules
		items.put(item(McRemix.ID, "iodine"), "I");
		items.put(ModFluids.chemical(Chemical.BROMINE).bucket().get(), "Br");
		items.put(ModElements.ampoules().get("krypton").get(), "Kr");
		items.put(ModElements.ampoules().get("xenon").get(), "Xe");
		// refinery leftovers (0.124.0): the vanadium button, gallium, cadmium, indium and thallium in every form, the
		// germanium and tellurium lumps, selenium red and grey, and magnesium, aluminium and zinc in their new forms
		Map.of("vanadium_button", "V", "gallium_nugget", "Ga", "germanium", "Ge", "red_selenium", "Se", "grey_selenium",
			"Se", "cadmium_ingot", "Cd", "indium_block", "In", "tellurium", "Te", "thallium_nugget", "Tl",
			"magnesium_ribbon", "Mg").forEach((id, symbol) -> items.put(item(McRemix.ID, id), symbol));
		Map.of("aluminium_powder", "Al", "zinc_dust", "Zn", "gallium_block", "Ga", "thallium_ingot", "Tl")
			.forEach((id, symbol) -> items.put(item(McRemix.ID, id), symbol));
		items.put(ModFluids.molten(MoltenMetal.GALLIUM).bucket().get(), "Ga");
		items.put(ModFluids.molten(MoltenMetal.CADMIUM).bucket().get(), "Cd");
		// the pegmatites (0.128.0): lithium in every form and its bucket, rubidium and caesium in their ampoules and
		// buckets
		Map.of("lithium_ingot", "Li", "lithium_nugget", "Li", "lithium_block", "Li", "rubidium_ampoule", "Rb",
			"caesium_ampoule", "Cs").forEach((id, symbol) -> items.put(item(McRemix.ID, id), symbol));
		items.put(ModFluids.molten(MoltenMetal.LITHIUM).bucket().get(), "Li");
		items.put(ModFluids.chemical(Chemical.MOLTEN_RUBIDIUM).bucket().get(), "Rb");
		items.put(ModFluids.chemical(Chemical.MOLTEN_CAESIUM).bucket().get(), "Cs");
		// the rare earths (0.129.0): the cast metals in every form and a bucket of one, the distilled crystals, the
		// buttons, zirconium and hafnium from sponge to block, and tantalum from powder to bar
		Map.of("lanthanum_ingot", "La", "cerium_nugget", "Ce", "praseodymium_block", "Pr", "neodymium_ingot", "Nd",
			"samarium_crystal", "Sm", "europium_crystal", "Eu", "thulium_crystal", "Tm", "ytterbium_crystal", "Yb")
			.forEach((id, symbol) -> items.put(item(McRemix.ID, id), symbol));
		Map.of("gadolinium_button", "Gd", "lutetium_button", "Lu", "yttrium_button", "Y", "scandium_button", "Sc",
			"thorium_button", "Th", "niobium_button", "Nb", "zirconium_sponge", "Zr", "hafnium_block", "Hf",
			"tantalum_powder", "Ta", "pressed_tantalum_bar", "Ta").forEach((id, symbol) -> items.put(item(McRemix.ID, id),
				symbol));
		items.put(item(McRemix.ID, "tantalum_bar"), "Ta");
		items.put(ModFluids.molten(MoltenMetal.NEODYMIUM).bucket().get(), "Nd");
		// uranium and what decays out of it (0.131.0): uranium from derby to block and its bucket, the radium bead, the
		// buttons of actinium and protactinium, and the ampoules of radon and of the helium uraninite gives off
		Map.of("uranium_derby", "U", "uranium_ingot", "U", "uranium_nugget", "U", "uranium_block", "U", "radium_bead",
			"Ra", "actinium_button", "Ac", "protactinium_button", "Pa", "radon_ampoule", "Rn", "helium_ampoule", "He")
			.forEach((id, symbol) -> items.put(item(McRemix.ID, id), symbol));
		items.put(ModFluids.molten(MoltenMetal.URANIUM).bucket().get(), "U");
		// the graphite pile (0.132.0): its graphite, technetium from powder to bar, the polonium bead, the buttons, the
		// films on their platinum discs, a disc on its own and the zirconium sheet the later slugs are canned in
		Map.of("graphite_block", "C", "technetium_powder", "Tc", "technetium_bar", "Tc", "polonium_bead", "Po",
			"neptunium_button", "Np", "plutonium_button", "Pu", "americium_button", "Am", "curium_button", "Cm",
			"promethium_button", "Pm", "berkelium_button", "Bk").forEach((id, symbol) -> items.put(item(McRemix.ID, id),
				symbol));
		Map.of("californium_button", "Cf", "einsteinium_film", "Es", "fermium_film", "Fm", "platinum_disc", "Pt",
			"zirconium_sheet", "Zr").forEach((id, symbol) -> items.put(item(McRemix.ID, id), symbol));
		items.forEach((item, symbol) -> {
			Element e = index.of(new ItemStack(item));
			h.assertTrue(e != null && e.symbol().equals(symbol),
				item + " should be " + symbol + " on its own, not " + (e == null ? "nothing" : e.symbol()));
		});
		// fluids, as a pipe or tank shows them, and by name, as JEI does; their flowing forms are the same fluid
		Map<Chemical, String> chemicals = Map.ofEntries(Map.entry(Chemical.HYDROGEN, "H"),
			Map.entry(Chemical.LIQUID_OXYGEN, "O"), Map.entry(Chemical.COMPRESSED_NITROGEN, "N"),
			Map.entry(Chemical.ARGON, "Ar"), Map.entry(Chemical.NEON, "Ne"), Map.entry(Chemical.HELIUM_3, "He"),
			Map.entry(Chemical.CHLORINE, "Cl"), Map.entry(Chemical.MOLTEN_SULFUR, "S"),
			Map.entry(Chemical.MOLTEN_SODIUM, "Na"), Map.entry(Chemical.MERCURY, "Hg"),
			Map.entry(Chemical.MERCURY_VAPOUR, "Hg"), Map.entry(Chemical.MOLTEN_POTASSIUM, "K"),
			Map.entry(Chemical.POTASSIUM_VAPOUR, "K"), Map.entry(Chemical.BROMINE, "Br"), Map.entry(Chemical.KRYPTON, "Kr"),
			Map.entry(Chemical.XENON, "Xe"), Map.entry(Chemical.MOLTEN_RUBIDIUM, "Rb"),
			Map.entry(Chemical.RUBIDIUM_VAPOUR, "Rb"), Map.entry(Chemical.MOLTEN_CAESIUM, "Cs"),
			Map.entry(Chemical.CAESIUM_VAPOUR, "Cs"), Map.entry(Chemical.RADON, "Rn"), Map.entry(Chemical.HELIUM, "He"));
		chemicals.forEach((chemical, symbol) -> {
			ModFluids.Liquid liquid = ModFluids.chemical(chemical);
			for (var fluid : List.of(liquid.source().get(), liquid.flowing().get())) {
				Element e = index.of(fluid);
				h.assertTrue(e != null && e.symbol().equals(symbol), fluid + " should be " + symbol);
			}
			Element named = index.ofName(liquid.type().get().getDescriptionId());
			h.assertTrue(named != null && named.symbol().equals(symbol), chemical.id + " should be " + symbol + " by name");
		});
		h.assertTrue(index.of(ModFluids.molten(MoltenMetal.COPPER).flowing().get()) == PeriodicTable.bySymbol("Cu"),
			"flowing molten copper is copper");
		// a flask is what it holds, as a bucket is
		Element flask = index.of(FlaskItem.of(new FluidStack(ModFluids.chemical(Chemical.LIQUID_NITROGEN).source().get(),
			250)));
		h.assertTrue(flask != null && flask.symbol().equals("N"), "a flask of liquid nitrogen is nitrogen, not " + flask);
		h.assertTrue(index.of(FlaskItem.of(new FluidStack(Fluids.WATER, 250))) == null, "a flask of water is no element");
		h.assertTrue(index.of(FlaskItem.of(FluidStack.EMPTY)) == null, "an empty flask is no element");
		h.assertTrue(index.of(ItemStack.EMPTY) == null, "nothing is no element");
		// alloys, compounds, mixtures and ores are not elements on their own
		for (Item item : List.of(ModItems.STEEL_INGOT.get(), ModItems.PIG_IRON.get(), ModItems.SALT.get(),
			ModItems.SLAG.get(), item("create", "brass_ingot"), item(McRemix.ID, "bronze_ingot"), Items.RAW_IRON,
			Items.QUARTZ, Items.LAVA_BUCKET, Items.WATER_BUCKET, Items.MILK_BUCKET, Items.COAL, Items.NETHERITE_INGOT,
			ModSilicon.ETCHED_WAFER.get(), ModSilicon.ETCHED_DIE.get(),
			// ores and oxides: mercury's, arsenic's and antimony's, white arsenic, and a cupel soaked with litharge
			item(McRemix.ID, "cinnabar"), item(McRemix.ID, "arsenopyrite"), item(McRemix.ID, "stibnite"),
			item(McRemix.ID, "white_arsenic"), item(McRemix.ID, "spent_cupel"),
			// the light metals' minerals, salts and go-betweens, crude boron (it still holds magnesium) and the anodes,
			// a bar on an iron strap (0.122.0)
			item(McRemix.ID, "sylvite"), item(McRemix.ID, "barite"), item(McRemix.ID, "magnesium_chloride"),
			item(McRemix.ID, "barium_sulfide"), item(McRemix.ID, "crude_boron"), item(McRemix.ID, "beryl_frit"),
			item(McRemix.ID, "beryllium_fluoride"), item(McRemix.ID, "magnesium_anode"), item(McRemix.ID, "zinc_anode"),
			// kelp ash holds iodine as a salt (0.123.0)
			item(McRemix.ID, "kelp_ash"),
			// the refinery's slags, oxides, sludges, sponges still full of liquor, thermite and calaverite (0.124.0)
			item(McRemix.ID, "vanadium_slag"), item(McRemix.ID, "vanadium_oxide"), item(McRemix.ID, "vanadium_thermite"),
			item(McRemix.ID, "germanium_oxide"), item(McRemix.ID, "acid_sludge"), item(McRemix.ID, "cadmium_sponge"),
			item(McRemix.ID, "thallium_sponge"), item(McRemix.ID, "calaverite"), item(McRemix.ID, "telluride_frit"),
			// the pegmatites' minerals and salts, and a lithium cell, whose lithium is in its cobalt oxide (0.128.0)
			item(McRemix.ID, "spodumene"), item(McRemix.ID, "pollucite"), item(McRemix.ID, "lithium_carbonate"),
			item(McRemix.ID, "rubidium_alum"), item(McRemix.ID, "lithium_cell"),
			// the rare earths' sands, minerals, salts, oxides, fluorides, charges and go-betweens (0.129.0)
			item(McRemix.ID, "heavy_sand"), item(McRemix.ID, "zircon"), item(McRemix.ID, "monazite"),
			item(McRemix.ID, "xenotime"), item(McRemix.ID, "columbite"), item(McRemix.ID, "cracked_monazite"),
			item(McRemix.ID, "thorium_hydroxide"), item(McRemix.ID, "ceria"), item(McRemix.ID, "hafnia"),
			item(McRemix.ID, "gadolinium_fluoride"), item(McRemix.ID, "yttrium_charge"),
			item(McRemix.ID, "niobium_thermite"), item(McRemix.ID, "potassium_tantalum_fluoride"),
			item(McRemix.ID, "zirconium_briquette"),
			// uranium's minerals and salts, the sealed can before it is fired, the radium-barium crystals and the
			// fluorides and charges of actinium and protactinium (0.131.0)
			item(McRemix.ID, "uraninite"), item(McRemix.ID, "carnotite"), item(McRemix.ID, "uranium_leach_residue"),
			item(McRemix.ID, "yellowcake"), item(McRemix.ID, "uranium_dioxide"), item(McRemix.ID, "green_salt"),
			item(McRemix.ID, "reduction_can"), item(McRemix.ID, "radium_barium_chloride"),
			item(McRemix.ID, "radium_chloride"), item(McRemix.ID, "actinium_fluoride"),
			item(McRemix.ID, "protactinium_charge"), item(McRemix.ID, "sodium_iodide"),
			// the pile's slugs, canned uranium, fresh and spent, the targets, sealed in aluminium, a neutron source, the
			// fluorides, charges and salts, silver plated with polonium, and the waste, raw and in glass (0.132.0)
			item(McRemix.ID, "fuel_slug"), item(McRemix.ID, "spent_fuel_slug"), item(McRemix.ID, "bismuth_target"),
			item(McRemix.ID, "irradiated_curium_target"), item(McRemix.ID, "radium_beryllium_source"),
			item(McRemix.ID, "plutonium_fluoride"), item(McRemix.ID, "californium_charge"),
			item(McRemix.ID, "ammonium_pertechnetate"), item(McRemix.ID, "polonium_plated_silver"),
			item(McRemix.ID, "silver_indium_cadmium_ingot"), item(McRemix.ID, "boron_carbide"),
			item(McRemix.ID, "calcined_waste"), item(McRemix.ID, "vitrified_waste"),
			ModFluids.molten(MoltenMetal.STEEL).bucket().get(), ModFluids.molten(MoltenMetal.BRASS).bucket().get()))
			h.assertTrue(index.of(new ItemStack(item)) == null, item + " is no element on its own");
		for (Chemical chemical : List.of(Chemical.AIR, Chemical.LIQUID_AIR, Chemical.HYDROGEN_CHLORIDE, Chemical.AMMONIA,
			Chemical.CARBON_DIOXIDE, Chemical.BLAST_FURNACE_GAS, Chemical.ARSENIC_FUMES, Chemical.BITTERN,
			Chemical.MOLTEN_MAGNESIUM_CHLORIDE,
			// bromine still in its liquor, iodine still in its kelp's, and krypton with xenon in it (0.123.0)
			Chemical.BROMINE_LIQUOR, Chemical.SPENT_BITTERN, Chemical.KELP_LIQUOR, Chemical.CRUDE_KRYPTON,
			// lithium still in its chloride, and the cell's electrolyte (0.128.0)
			Chemical.MOLTEN_LITHIUM_CHLORIDE, Chemical.LITHIUM_ELECTROLYTE,
			// the rare earths' liquors, still salts in water, and the bank's solvent and the Kroll process's gases
			// (0.129.0)
			Chemical.MONAZITE_LIQUOR, Chemical.NEODYMIUM_LIQUOR, Chemical.YTTRIUM_LIQUOR, Chemical.TANTALUM_LIQUOR,
			Chemical.EXTRACTANT, Chemical.ZIRCONIUM_TETRACHLORIDE,
			// and the refinery's liquors and gases (0.124.0)
			Chemical.SPENT_LIQUOR, Chemical.ZINC_LIQUOR, Chemical.RESIDUE_LIQUOR, Chemical.GERMANIUM_CHLORIDE,
			Chemical.INDIUM_LIQUOR, Chemical.SELENIUM_DIOXIDE, Chemical.TELLURIDE_LIQUOR,
			// uranium's liquors, radium still in water or in mercury, and radon still in its emanation (0.131.0)
			Chemical.URANIUM_LIQUOR, Chemical.TAILINGS_LIQUOR, Chemical.ACTINIUM_LIQUOR, Chemical.PROTACTINIUM_LIQUOR,
			Chemical.RADIUM_SOLUTION, Chemical.RADIUM_AMALGAM, Chemical.RADIUM_EMANATION,
			// spent fuel's liquor, the element liquors the bank parts out of it and the targets', and the waste (0.132.0)
			Chemical.SPENT_FUEL_LIQUOR, Chemical.PLUTONIUM_LIQUOR, Chemical.TECHNETIUM_LIQUOR, Chemical.FERMIUM_LIQUOR,
			Chemical.FISSION_WASTE_LIQUOR, Chemical.POLONIUM_LIQUOR))
			h.assertTrue(index.of(ModFluids.chemical(chemical).source().get()) == null, chemical.id + " is no element");
		// everything the index finds is in esoterra_core:elements, as the generator wrote it, buckets included
		var tag = ForgeRegistries.ITEMS.tags().getTag(TagKey.create(Registries.ITEM, McRemix.asResource("elements")));
		for (Item item : index.items().keySet())
			h.assertTrue(tag.contains(item), item + " is an element but not in esoterra_core:elements");
		h.assertTrue(index.items().size() >= 70, "only " + index.items().size() + " items are elements on their own");
		h.succeed();
	}

	/**
	 * Every gas has its Sealed Ampoule (0.120.0), in its element's tag, so it counts as the element and draws its Bohr
	 * model. A Pressurizer turned to seal draws a glass bottle shut round a millibucket of the gas, a bottle alone in its
	 * vessel; and a glass pane still waits for the rest of a barretter with hydrogen in the tank, rather than being
	 * sealed into an ampoule on its own.
	 */
	@GameTest(template = GT.PLATFORM)
	public static void everyGasIsSealedInAnAmpoule(GameTestHelper h) {
		Elements.Index index = Elements.index();
		Map<String, String> elementOf = new java.util.HashMap<>(Map.of("hydrogen", "hydrogen", "helium_3", "helium",
			"nitrogen", "nitrogen", "oxygen", "oxygen", "neon", "neon", "chlorine", "chlorine", "argon", "argon",
			"krypton", "krypton", "xenon", "xenon"));
		// the helium uraninite gives off, and radon frozen out of radium's emanation (0.131.0)
		elementOf.put("helium", "helium");
		elementOf.put("radon", "radon");
		h.assertTrue(ModElements.ampoules().keySet().equals(elementOf.keySet()),
			"every gas in the game should have an ampoule: " + ModElements.ampoules().keySet());
		List<VacuumSealingRecipe> seals = VacuumSealingRecipe.all(h.getLevel());
		ModElements.ampoules().forEach((gas, entry) -> {
			Item ampoule = entry.get();
			Element element = PeriodicTable.byId(elementOf.get(gas));
			h.assertTrue(index.of(new ItemStack(ampoule)) == element, gas + "'s ampoule should be " + element.id());
			Fluid fluid = ForgeRegistries.FLUIDS.getValue(McRemix.asResource(gas));
			h.assertTrue(fluid != null && fluid != Fluids.EMPTY, "no gas " + gas);
			List<VacuumSealingRecipe> found = seals.stream().filter(r -> r.sealed().is(ampoule)).toList();
			h.assertTrue(found.size() == 1, gas + "'s ampoule should be sealed by one recipe, not " + found.size());
			VacuumSealingRecipe seal = found.get(0);
			h.assertTrue(seal.getIngredients().size() == 1
				&& seal.getIngredients().get(0).test(new ItemStack(Items.GLASS_BOTTLE)),
				gas + "'s ampoule should be a glass bottle sealed");
			h.assertTrue(seal.gas() != null && seal.gas().test(new FluidStack(fluid, 1))
				&& seal.gas().getRequiredAmount() == 1, gas + "'s ampoule should hold a millibucket of it");
			ItemStackHandler vessel = new ItemStackHandler(4);
			vessel.setStackInSlot(0, new ItemStack(Items.GLASS_BOTTLE, 3));
			h.assertTrue(VacuumSealingRecipe.find(h.getLevel(), vessel, new FluidStack(fluid, 10))
				.filter(r -> r.sealed().is(ampoule)).isPresent(), "a bottle with " + gas + " waiting should seal its ampoule");
		});
		Fluid hydrogen = ModFluids.chemical(Chemical.HYDROGEN).source().get();
		ItemStackHandler barretter = new ItemStackHandler(4);
		barretter.setStackInSlot(0, new ItemStack(Items.GLASS_PANE));
		barretter.setStackInSlot(1, new ItemStack(item("powergrid", "iron_wire")));
		h.assertTrue(VacuumSealingRecipe.find(h.getLevel(), barretter, new FluidStack(hydrogen, 100)).isEmpty(),
			"a pane and wire in hydrogen should wait for a barretter's plate, not be sealed as they are");
		h.succeed();
	}

	/**
	 * Every element has its hidden advancement (0.120.0), which the quest book's Periodic Table waits on: it has no
	 * display, so earning it pops up nothing, and it is met by holding anything the element is on its own, a flask of
	 * it as much as an ingot, and never a compound.
	 */
	@GameTest(template = GT.PLATFORM)
	public static void everyElementHasAHiddenAdvancement(GameTestHelper h) {
		var advancements = h.getLevel().getServer().getAdvancements();
		Map<String, HoldsElementTrigger.Instance> holds = new java.util.HashMap<>();
		for (Element e : PeriodicTable.all()) {
			Advancement a = advancements.getAdvancement(McRemix.asResource("elements/" + e.id()));
			h.assertTrue(a != null, e.id() + " has no advancement");
			h.assertTrue(a.getDisplay() == null, e.id() + "'s advancement should show nothing when earned");
			h.assertTrue(a.getCriteria().size() == 1 && a.getCriteria().get("holds") != null
				&& a.getCriteria().get("holds").getTrigger() instanceof HoldsElementTrigger.Instance i && i.element() == e,
				e.id() + "'s advancement should be earned by holding " + e.id());
			holds.put(e.id(), (HoldsElementTrigger.Instance) a.getCriteria().get("holds").getTrigger());
		}
		h.assertTrue(holds.get("copper").matches(new ItemStack(Items.COPPER_INGOT)), "a copper ingot is copper");
		h.assertTrue(holds.get("copper").matches(new ItemStack(Items.WAXED_OXIDIZED_COPPER)), "patina is still copper");
		h.assertTrue(!holds.get("copper").matches(new ItemStack(Items.IRON_INGOT)), "an iron ingot is no copper");
		h.assertTrue(holds.get("nitrogen").matches(FlaskItem.of(new FluidStack(
			ModFluids.chemical(Chemical.LIQUID_NITROGEN).source().get(), 250))), "a flask of liquid nitrogen is nitrogen");
		h.assertTrue(holds.get("sodium").matches(new ItemStack(ModFluids.chemical(Chemical.MOLTEN_SODIUM).bucket().get())),
			"a bucket of molten sodium is sodium");
		h.assertTrue(holds.get("helium").matches(new ItemStack(ModElements.ampoules().get("helium_3").get())),
			"an ampoule of helium-3 is helium");
		h.assertTrue(!holds.get("sodium").matches(new ItemStack(ModItems.SALT.get())), "salt is no sodium");
		h.assertTrue(!holds.get("chlorine").matches(new ItemStack(ModItems.SALT.get())), "salt is no chlorine");
		h.succeed();
	}

	/**
	 * Holding an element earns its advancement the moment it comes into a real player's inventory (0.120.0), told by
	 * the call that tells vanilla's inventory_changed criterion, which the game makes for every slot that changes: a
	 * copper ingot earns copper's, a lump of salt nothing. (Forge's mock player can't join a GameTest server, and a fake
	 * player never earns advancements, so the player here is a plain one that never joins, on a connection to nowhere.)
	 */
	@GameTest(template = GT.PLATFORM)
	public static void holdingAnElementEarnsItsAdvancement(GameTestHelper h) {
		var server = h.getLevel().getServer();
		Advancement copper = server.getAdvancements().getAdvancement(McRemix.asResource("elements/copper"));
		Advancement sodium = server.getAdvancements().getAdvancement(McRemix.asResource("elements/sodium"));
		ServerPlayer player = new ServerPlayer(server, h.getLevel(), new GameProfile(UUID.randomUUID(), "element_test"));
		// a connection to nowhere, which holds on to what is sent to it
		new ServerGamePacketListenerImpl(server, new Connection(PacketFlow.SERVERBOUND), player);
		try {
			h.assertTrue(!player.getAdvancements().getOrStartProgress(copper).isDone(), "a new player holds no copper");
			// the game tells the criterion the stack now in the slot: Inventory.add empties the one it is given
			ItemStack salt = new ItemStack(ModItems.SALT.get());
			player.getInventory().add(salt.copy());
			CriteriaTriggers.INVENTORY_CHANGED.trigger(player, player.getInventory(), salt);
			h.assertTrue(!player.getAdvancements().getOrStartProgress(sodium).isDone(), "holding salt is no sodium");
			ItemStack ingot = new ItemStack(Items.COPPER_INGOT);
			player.getInventory().add(ingot.copy());
			CriteriaTriggers.INVENTORY_CHANGED.trigger(player, player.getInventory(), ingot);
			h.assertTrue(player.getAdvancements().getOrStartProgress(copper).isDone(),
				"picking up a copper ingot should tick copper off");
		} finally {
			player.getAdvancements().stopListening();
		}
		h.succeed();
	}

	private static Item item(String namespace, String id) {
		Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(namespace, id));
		if (item == null || item == Items.AIR)
			throw new IllegalStateException("no item " + namespace + ":" + id);
		return item;
	}

	/** The symbol's and caption's widths in the game's font, near enough: five pixels a letter and one between. */
	static BohrModel model(Element e) {
		String caption = e.id() + " · " + e.number();
		return new BohrModel(e, 6 * e.symbol().length() - 1, 6 * caption.length() - 1);
	}

	/**
	 * Every model fits its tooltip, its symbol fits its nucleus, it holds every electron (two atoms' worth for a pair,
	 * the shared ones inside both outer shells), and no electron is ever drawn over another as they go round: sampled
	 * through a minute of turning, and the cycle comes round whole.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 400)
	public static void bohrModelsFitAndKeepTheirElectronsApart(GameTestHelper h) {
		for (int k = 0; k < 7; k++)
			h.assertTrue(BohrModel.CYCLE % Math.round(BohrModel.TURN * 1000 * (k + 1)) == 0,
				"shell " + (k + 1) + " should come round whole in a cycle");
		h.assertTrue(BohrModel.seconds(BohrModel.CYCLE + 1500) == 1.5 && BohrModel.seconds(-500) >= 0,
			"the clock should wrap round the cycle");
		for (Element e : PeriodicTable.all()) {
			int symbolWidth = 6 * e.symbol().length() - 1;
			BohrModel m = model(e);
			String name = e.symbol() + "'s model";
			boolean pair = BohrModel.PAIRS && e.diatomic();
			// oganesson's seven shells, and iodine's two atoms of five, as wide as a tooltip should get
			h.assertTrue(m.modelWidth <= (pair ? 120 : 80) && m.modelHeight <= 80 && m.width >= m.modelWidth,
				name + " is " + m.modelWidth + " by " + m.modelHeight + " pixels, too big for a tooltip");
			for (int[] span : m.spans)
				h.assertTrue(span[0] >= 0 && span[0] + span[2] <= m.width && span[1] >= 0 && span[1] < m.modelHeight,
					name + " paints outside itself at " + span[0] + ", " + span[1]);
			h.assertTrue(m.captionX >= 0 && m.captionY >= m.modelHeight && m.height == m.captionY + BohrModel.LINE,
				name + "'s caption should sit under it");
			h.assertTrue(m.nuclei.size() == (pair ? 2 : 1) && m.symbols.size() == m.nuclei.size(), name + "'s nuclei");
			for (int i = 0; i < m.nuclei.size(); i++) {
				int[] n = m.nuclei.get(i), s = m.symbols.get(i);
				// the symbol's corners, seven pixels high, inside the rim
				for (int[] corner : new int[][] { { s[0], s[1] }, { s[0] + symbolWidth, s[1] },
					{ s[0], s[1] + 7 }, { s[0] + symbolWidth, s[1] + 7 } })
					h.assertTrue(Math.hypot(corner[0] - n[0] - 0.5, corner[1] - n[1] - 0.5) < n[2],
						name + "'s symbol overflows its nucleus");
			}
			int expected = pair ? 2 * e.number() : e.number();
			int count = m.orbits.stream().mapToInt(BohrModel.Orbit::count).sum() + m.electrons.size();
			h.assertTrue(count == expected, name + " holds " + count + " electrons, not " + expected);
			h.assertTrue(m.orbits.size() == (pair ? 2 * (e.shells().size() - 1) : e.shells().size()),
				name + " has " + m.orbits.size() + " shells going round");
			if (pair) {
				// the shared pairs sit in the overlap, clear of both outer rings
				int outer = m.rings.stream().mapToInt(r -> r[2]).max().orElseThrow();
				long shared = m.electrons.stream().filter(at -> m.nuclei.stream()
					.allMatch(n -> Math.hypot(at[0] - n[0], at[1] - n[1]) < outer - 1.5)).count();
				h.assertTrue(shared == 2 * e.bondOrder(), name + " shares " + shared + " electrons, not " + 2 * e.bondOrder());
				long lone = m.electrons.stream().filter(at -> m.nuclei.stream()
					.anyMatch(n -> Math.abs(Math.hypot(at[0] - n[0], at[1] - n[1]) - outer) <= 1)).count();
				h.assertTrue(lone == 2 * (e.valence() - e.bondOrder()), name + " has " + lone + " lone electrons");
			}
			for (int t = 0; t < 120; t++) {
				Set<Long> solid = new HashSet<>();
				for (int[] at : m.electronsAt(t * 0.5))
					for (int[] p : BohrModel.dot(at[0], at[1])) {
						h.assertTrue(p[0] >= 0 && p[0] < m.width && p[1] >= 0 && p[1] < m.modelHeight,
							name + " draws an electron outside itself at " + t * 0.5 + " s");
						if (p[2] == 0xFF)
							h.assertTrue(solid.add((long) p[0] << 32 | p[1] & 0xFFFFFFFFL),
								name + " draws two electrons over each other at " + p[0] + ", " + p[1] + ", " + t * 0.5 + " s");
					}
			}
		}
		h.succeed();
	}
}
