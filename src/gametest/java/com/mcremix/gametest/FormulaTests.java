package com.mcremix.gametest;

import java.io.IOException;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Stream;

import com.google.gson.JsonParser;
import com.mcremix.McRemix;
import com.mcremix.element.Elements;
import com.mcremix.fluids.Chemical;
import com.mcremix.formula.Formulas;
import com.mcremix.formula.StructuralFormula;
import com.mcremix.formula.StructuralFormula.Atom;
import com.mcremix.formula.StructuralFormula.Bond;
import com.mcremix.formula.StructuralFormula.Kind;
import com.mcremix.registry.ModFluids;
import com.mcremix.registry.ModItems;
import com.mcremix.registry.ModPowerGrid;
import com.mcremix.registry.ModSilicon;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Structural formulas (Taran, 0.25.0): each drawing holds the atoms its written formula does, or a whole number of
 * times as many for a corner of a crystal, its charges come to nothing, and what each lists exists. Every compound the
 * card named shows one: this mod's chemicals and their buckets, its plastics and minerals, and Create's and
 * Minecraft's water, ice, sugar, quartz, limestone, calcite, clay and bone meal. A material of one element showed its
 * symbol alone from 0.26.0; since 0.118.0 it shows its Bohr model instead, and no formula ({@link ElementTests}).
 */
@GameTestHolder(McRemix.ID)
@PrefixGameTestTemplate(false)
public class FormulaTests {
	/** Every structural formula the mod ships, by file name, read straight out of the mod. */
	static Map<String, StructuralFormula> formulas() {
		Path dir = ModList.get().getModFileById(McRemix.ID).getFile().findResource("assets", McRemix.ID, "formulas");
		Map<String, StructuralFormula> formulas = new TreeMap<>();
		try (Stream<Path> files = Files.list(dir)) {
			for (Path file : files.toList())
				try (Reader reader = Files.newBufferedReader(file)) {
					formulas.put(file.getFileName().toString().replace(".json", ""),
						StructuralFormula.fromJson(JsonParser.parseReader(reader).getAsJsonObject()));
				}
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
		return formulas;
	}

	@GameTest(template = GT.PLATFORM)
	public static void everyDrawingHoldsWhatItsFormulaSays(GameTestHelper h) {
		Map<String, StructuralFormula> formulas = formulas();
		h.assertTrue(formulas.size() >= 30, "the mod should ship 30 formulas or more, it ships " + formulas.size());
		formulas.forEach((name, formula) -> {
			Map<String, Integer> written = StructuralFormula.count(formula.formula());
			Map<String, Double> drawn = formula.drawnAtoms();
			h.assertTrue(written.keySet().equals(drawn.keySet()),
				name + " draws " + drawn + " for " + formula.formula() + ", " + written);
			double times = drawn.get(written.keySet().iterator().next()) / written.values().iterator().next();
			for (String element : written.keySet()) {
				double t = drawn.get(element) / written.get(element);
				h.assertTrue(Math.abs(t - times) < 1e-6 && Math.abs(t - Math.rint(t)) < 1e-6 && t >= 1,
					name + " draws " + drawn + ", not a whole number of " + formula.formula());
				h.assertTrue(StructuralFormula.COLOURS.containsKey(element), name + " has " + element + ", which has no colour");
			}
			h.assertTrue(formula.charge() == 0, name + "'s charges come to " + formula.charge());
			List<Atom> atoms = formula.atoms();
			for (int i = 0; i < atoms.size(); i++) {
				int at = i;
				long bonds = formula.bonds().stream().filter(b -> b.from() == at || b.to() == at).count();
				if (atoms.get(i).isPoint())
					h.assertTrue(bonds == 1, name + "'s point " + i + " should end one bond, it ends " + bonds);
				for (StructuralFormula.Token token : StructuralFormula.tokens(atoms.get(i).label()))
					h.assertTrue(token.kind() != Kind.TEXT, name + " labels an atom " + atoms.get(i).label());
			}
			for (Bond bond : formula.bonds())
				h.assertTrue(bond.order() >= 0 && bond.order() <= 3, name + " has a bond of order " + bond.order());
			for (ResourceLocation id : formula.items())
				h.assertTrue(ForgeRegistries.ITEMS.containsKey(id), name + " lists " + id + ", which is no item");
			for (ResourceLocation id : formula.fluids())
				h.assertTrue(ForgeRegistries.FLUIDS.containsKey(id), name + " lists " + id + ", which is no fluid");
			h.assertTrue(!formula.items().isEmpty() || !formula.fluids().isEmpty(), name + " is shown by nothing");
		});
		h.succeed();
	}

	/** The written formulas read as chemists write them. */
	@GameTest(template = GT.PLATFORM)
	public static void writtenFormulasCountTheirAtoms(GameTestHelper h) {
		h.assertTrue(StructuralFormula.count("Ca5(PO4)3OH").equals(Map.of("Ca", 5, "P", 3, "O", 13, "H", 1)),
			"Ca5(PO4)3OH should hold 5 Ca, 3 P, 13 O and an H");
		h.assertTrue(StructuralFormula.count("(C2H4)n").equals(Map.of("C", 2, "H", 4)), "(C2H4)n's unit is C2H4");
		h.assertTrue(StructuralFormula.count("NaCl in H2O").equals(Map.of("Na", 1, "Cl", 1, "H", 2, "O", 1)),
			"salt water should hold both");
		h.assertTrue(StructuralFormula.count("C2H5OH").equals(Map.of("C", 2, "H", 6, "O", 1)), "ethanol is C2H6O");
		h.assertTrue(StructuralFormula.charge("3-") == -3 && StructuralFormula.charge("+") == 1, "charges as written");
		h.succeed();
	}

	/** What is too many things at once to show a formula for. */
	static final Set<Chemical> MIXTURES = EnumSet.of(Chemical.COAL_TAR, Chemical.PITCH, Chemical.CRUDE_OIL,
		Chemical.HEAVY_OIL, Chemical.HOT_HEAVY_OIL, Chemical.FUEL_OIL, Chemical.BITUMEN,
		// lepidolite's liquor, and the alum liquor recrystallised from it, hold the alums of three metals (0.128.0)
		Chemical.LEPIDOLITE_LIQUOR, Chemical.ALUM_LIQUOR,
		// monazite's and xenotime's liquors hold a dozen rare earths each, columbite's two metals' fluoride acids, and
		// red mud's iron, aluminium, titanium and a trace of scandium (0.129.0)
		Chemical.MONAZITE_LIQUOR, Chemical.LIGHT_RARE_EARTH_LIQUOR, Chemical.HEAVY_RARE_EARTH_LIQUOR,
		Chemical.COLUMBITE_LIQUOR, Chemical.RED_MUD_LIQUOR,
		// the tailings liquor holds all the uranium ore's leftovers, the amalgam radium in mercury, and the emanation
		// radon in the hydrogen and oxygen radium's rays split out of water (0.131.0)
		Chemical.TAILINGS_LIQUOR, Chemical.RADIUM_AMALGAM, Chemical.RADIUM_EMANATION,
		// spent fuel's liquor and its waste hold every fission product, the target liquors three to five actinides, and
		// polonium's liquor bismuth's chloride with polonium's in it (0.132.0)
		Chemical.SPENT_FUEL_LIQUOR, Chemical.FISSION_WASTE_LIQUOR, Chemical.PLUTONIUM_TARGET_LIQUOR,
		Chemical.CURIUM_TARGET_LIQUOR, Chemical.POLONIUM_LIQUOR,
		// a neptunium target's liquor holds its neptunium, the plutonium-238 made in it and fission products (0.133.0)
		Chemical.NEPTUNIUM_TARGET_LIQUOR);

	/**
	 * The chemicals that are elements on their own, which show their Bohr models (0.118.0; mercury since 0.121.0,
	 * potassium since 0.122.0, bromine, krypton and xenon since 0.123.0, fluorine since 0.127.0, rubidium and caesium
	 * since 0.128.0, radon and helium-4 since 0.131.0, helium compressed and liquid since 0.134.0).
	 */
	static final Set<Chemical> ELEMENTS = EnumSet.of(Chemical.HYDROGEN, Chemical.HOT_COMPRESSED_HYDROGEN,
		Chemical.COMPRESSED_HYDROGEN, Chemical.LIQUID_HYDROGEN, Chemical.HELIUM_3, Chemical.NITROGEN,
		Chemical.HOT_COMPRESSED_NITROGEN, Chemical.COMPRESSED_NITROGEN, Chemical.LIQUID_NITROGEN, Chemical.OXYGEN,
		Chemical.HOT_COMPRESSED_OXYGEN, Chemical.COMPRESSED_OXYGEN, Chemical.LIQUID_OXYGEN, Chemical.NEON,
		Chemical.MOLTEN_SODIUM, Chemical.MOLTEN_SULFUR, Chemical.CHLORINE, Chemical.ARGON, Chemical.MERCURY,
		Chemical.MERCURY_VAPOUR, Chemical.MOLTEN_POTASSIUM, Chemical.POTASSIUM_VAPOUR, Chemical.BROMINE, Chemical.KRYPTON,
		Chemical.XENON, Chemical.FLUORINE, Chemical.MOLTEN_RUBIDIUM, Chemical.RUBIDIUM_VAPOUR, Chemical.MOLTEN_CAESIUM,
		Chemical.CAESIUM_VAPOUR, Chemical.RADON, Chemical.HELIUM, Chemical.HOT_COMPRESSED_HELIUM,
		Chemical.COMPRESSED_HELIUM, Chemical.LIQUID_HELIUM);

	@GameTest(template = GT.PLATFORM)
	public static void compoundsShowTheirFormulas(GameTestHelper h) {
		Formulas.Index index = Formulas.Index.of(formulas().values());
		Elements.Index elements = Elements.index();
		for (Chemical chemical : Chemical.values()) {
			// coal tar and pitch are mixtures of many things, and so are crude oil and its heavy cuts (0.33.0); an
			// element on its own shows its Bohr model instead (0.118.0)
			boolean element = ELEMENTS.contains(chemical), compound = !MIXTURES.contains(chemical) && !element;
			h.assertTrue((elements.of(chemical.fluid()) != null) == element,
				chemical.id + (element ? " is an element on its own" : " is no element on its own"));
			h.assertTrue((index.of(chemical.fluid()) != null) == compound,
				chemical.id + (compound ? " should show its formula" : " should show none"));
			if (!chemical.gas)
				h.assertTrue((index.of(new ItemStack(ModFluids.chemical(chemical).bucket().get())) != null) == compound,
					chemical.id + "'s bucket should show " + (compound ? "its formula" : "none"));
			if (compound)
				h.assertTrue(index.ofName(chemical.fluid().getFluidType().getDescriptionId()) == index.of(chemical.fluid()),
					chemical.id + " should show its formula by name, where JEI shows it");
		}
		for (Item item : List.of(ModItems.SALT.get(), ModItems.ALUMINA.get(), ModItems.ALUMINIUM_HYDROXIDE.get(),
			ModItems.RUTILE.get(), ModItems.TITANIUM_DIOXIDE.get(), ModItems.POLYETHYLENE_PELLETS.get(),
			ModItems.PVC_RESIN.get(), ModItems.PVC_SHEET.get(), ModItems.BAKELITE.get(), ModItems.NAPHTHALENE.get(),
			ModItems.SODA_ASH.get(), ModItems.QUICKLIME.get(), ModItems.SLAKED_LIME.get(), ModItems.CHALK.get(),
			ModPowerGrid.ZINC_OXIDE.get(), ModPowerGrid.PHOSPHOR.get(), Items.WATER_BUCKET, Items.ICE,
			Items.SNOWBALL, Items.SUGAR, Items.QUARTZ, Items.CALCITE, Items.CLAY_BALL, Items.BONE_MEAL,
			ForgeRegistries.ITEMS.getValue(new ResourceLocation("create", "limestone")),
			ForgeRegistries.ITEMS.getValue(new ResourceLocation("create", "rose_quartz"))))
			h.assertTrue(index.of(new ItemStack(item)) != null, item + " should show its formula");
		h.assertTrue(index.of(Fluids.WATER) == index.of(new ItemStack(Items.ICE)), "ice should show water's formula");
		for (Item item : List.of(Items.LAVA_BUCKET, Items.MILK_BUCKET, ModItems.SLAG.get()))
			h.assertTrue(index.of(new ItemStack(item)) == null, item + " is no compound, and should show no formula");
		// a material of one element showed that element's symbol alone (Taran, 0.26.0), and since 0.118.0 shows its Bohr
		// model instead: no formula
		for (Item item : List.of(Items.IRON_INGOT, Items.GOLD_NUGGET, Items.DIAMOND, Items.COPPER_BLOCK,
			ForgeRegistries.ITEMS.getValue(McRemix.asResource("aluminium_sheet")),
			ForgeRegistries.ITEMS.getValue(McRemix.asResource("titanium_ingot")),
			ForgeRegistries.ITEMS.getValue(McRemix.asResource("tin_ingot")),
			ForgeRegistries.ITEMS.getValue(McRemix.asResource("molten_lead_bucket")),
			ForgeRegistries.ITEMS.getValue(McRemix.asResource("native_copper")),
			ForgeRegistries.ITEMS.getValue(new ResourceLocation("create", "zinc_nugget")),
			ModFluids.chemical(Chemical.MOLTEN_SODIUM).bucket().get(), ModSilicon.N_TYPE_WAFER.get(),
			ModSilicon.RED_PHOSPHORUS.get())) {
			h.assertTrue(index.of(new ItemStack(item)) == null, item + " is an element on its own, and shows no formula");
			h.assertTrue(elements.of(new ItemStack(item)) != null, item + " should show its Bohr model");
		}
		// and the ores' minerals show theirs, as rutile always has (0.46.1)
		Map<String, String> minerals = new java.util.TreeMap<>(Map.of("hematite", "Fe2O3", "magnetite", "Fe3O4",
			"pyrite", "FeS2", "chalcopyrite", "CuFeS2", "malachite", "Cu2CO3(OH)2", "sphalerite", "ZnS", "ilmenite",
			"FeTiO3", "cassiterite", "SnO2", "galena", "PbS", "litharge", "PbO"));
		// the moon's armalcolite (0.54.0), written doubled to keep its counts whole
		minerals.put("armalcolite", "MgFeTi4O10");
		// the light metals' minerals (0.122.0)
		minerals.put("sylvite", "KCl");
		minerals.put("barite", "BaSO4");
		minerals.put("celestine", "SrSO4");
		// and the pegmatites' (0.128.0)
		minerals.put("spodumene", "LiAlSi2O6");
		minerals.put("lepidolite", "KLi2AlSi4O10F2");
		minerals.put("pollucite", "CsAlSi2O6");
		// and the heavy sand's (0.129.0), monazite and xenotime as their commonest ends
		minerals.put("zircon", "ZrSiO4");
		minerals.put("monazite", "CePO4");
		minerals.put("xenotime", "YPO4");
		minerals.put("columbite", "FeNb2O6");
		// and uranium's (0.131.0), and the salts its road goes through
		minerals.put("uraninite", "UO2");
		minerals.put("carnotite", "K2(UO2)2(VO4)2");
		minerals.put("yellowcake", "Na2U2O7");
		minerals.put("green_salt", "UF4");
		minerals.put("radium_chloride", "RaCl2");
		minerals.put("scintillation_crystal", "NaI");
		minerals.forEach((id, written) -> {
			StructuralFormula formula = index.of(new ItemStack(ForgeRegistries.ITEMS.getValue(McRemix.asResource(id))));
			h.assertTrue(formula != null && formula.formula().equals(written),
				id + " should show " + written + ", not " + (formula == null ? "nothing" : formula.formula()));
		});
		h.succeed();
	}
}
