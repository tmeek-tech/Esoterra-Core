package com.mcremix.element;

import static com.mcremix.element.Element.Category.*;
import static com.mcremix.element.Element.State.*;

import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

import com.mcremix.element.Element.Category;
import com.mcremix.element.Element.State;

/**
 * The 118 elements (0.118.0), in order. Electrons per shell are each element's ground state, as PubChem gives them
 * (lawrencium's last electron in 7p, as measured in 2015); a superheavy element's are the predicted ones. Colours are
 * the ones the structural formulas have always drawn (carbon grey, oxygen red, copper copper), and for the rest Jmol's
 * CPK colours, lightened to stand out on a tooltip's dark ground; {@link com.mcremix.formula.StructuralFormula#COLOURS}
 * draws them too.
 */
public final class PeriodicTable {
	private PeriodicTable() {}

	private static final List<Element> ELEMENTS = List.of(
		e(1, "H", "hydrogen", 0xFFFFFF, GAS, NONMETAL, 1, "1"),
		e(2, "He", "helium", 0xD9FFFF, GAS, NOBLE_GAS, 18, "2"),
		e(3, "Li", "lithium", 0xCC80FF, SOLID, ALKALI_METAL, 1, "2 1"),
		e(4, "Be", "beryllium", 0xCAED5A, SOLID, ALKALINE_EARTH_METAL, 2, "2 2"),
		e(5, "B", "boron", 0xFFB5B5, SOLID, METALLOID, 13, "2 3"),
		e(6, "C", "carbon", 0x909090, SOLID, NONMETAL, 14, "2 4"),
		e(7, "N", "nitrogen", 0x6F8CFF, GAS, NONMETAL, 15, "2 5"),
		e(8, "O", "oxygen", 0xFF4A4A, GAS, NONMETAL, 16, "2 6"),
		e(9, "F", "fluorine", 0x90E050, GAS, HALOGEN, 17, "2 7"),
		e(10, "Ne", "neon", 0xB3E3F5, GAS, NOBLE_GAS, 18, "2 8"),
		e(11, "Na", "sodium", 0xAB5CF2, SOLID, ALKALI_METAL, 1, "2 8 1"),
		e(12, "Mg", "magnesium", 0xA0E060, SOLID, ALKALINE_EARTH_METAL, 2, "2 8 2"),
		e(13, "Al", "aluminium", 0xF0A8C0, SOLID, POST_TRANSITION_METAL, 13, "2 8 3"),
		e(14, "Si", "silicon", 0xF0C8A0, SOLID, METALLOID, 14, "2 8 4"),
		e(15, "P", "phosphorus", 0xFF8000, SOLID, NONMETAL, 15, "2 8 5"),
		e(16, "S", "sulfur", 0xE8D838, SOLID, NONMETAL, 16, "2 8 6"),
		e(17, "Cl", "chlorine", 0x3FE03F, GAS, HALOGEN, 17, "2 8 7"),
		e(18, "Ar", "argon", 0x80D1E3, GAS, NOBLE_GAS, 18, "2 8 8"),
		e(19, "K", "potassium", 0xA769DD, SOLID, ALKALI_METAL, 1, "2 8 8 1"),
		e(20, "Ca", "calcium", 0xA8E6A0, SOLID, ALKALINE_EARTH_METAL, 2, "2 8 8 2"),
		e(21, "Sc", "scandium", 0xE6E6E6, SOLID, TRANSITION_METAL, 3, "2 8 9 2"),
		e(22, "Ti", "titanium", 0xC8CCD2, SOLID, TRANSITION_METAL, 4, "2 8 10 2"),
		e(23, "V", "vanadium", 0xA6A6AB, SOLID, TRANSITION_METAL, 5, "2 8 11 2"),
		e(24, "Cr", "chromium", 0x8A99C7, SOLID, TRANSITION_METAL, 6, "2 8 13 1"),
		e(25, "Mn", "manganese", 0x9F7EC9, SOLID, TRANSITION_METAL, 7, "2 8 13 2"),
		e(26, "Fe", "iron", 0xE06633, SOLID, TRANSITION_METAL, 8, "2 8 14 2"),
		e(27, "Co", "cobalt", 0xF090A0, SOLID, TRANSITION_METAL, 9, "2 8 15 2"),
		e(28, "Ni", "nickel", 0x6ED86E, SOLID, TRANSITION_METAL, 10, "2 8 16 2"),
		e(29, "Cu", "copper", 0xE08A48, SOLID, TRANSITION_METAL, 11, "2 8 18 1"),
		e(30, "Zn", "zinc", 0xA8ACD8, SOLID, TRANSITION_METAL, 12, "2 8 18 2"),
		e(31, "Ga", "gallium", 0xC28F8F, SOLID, POST_TRANSITION_METAL, 13, "2 8 18 3"),
		e(32, "Ge", "germanium", 0x94B3B3, SOLID, METALLOID, 14, "2 8 18 4"),
		e(33, "As", "arsenic", 0xBD80E3, SOLID, METALLOID, 15, "2 8 18 5"),
		e(34, "Se", "selenium", 0xEDB65A, SOLID, NONMETAL, 16, "2 8 18 6"),
		e(35, "Br", "bromine", 0xDB6C6C, LIQUID, HALOGEN, 17, "2 8 18 7"),
		e(36, "Kr", "krypton", 0x70C1D7, GAS, NOBLE_GAS, 18, "2 8 18 8"),
		e(37, "Rb", "rubidium", 0xA46DD9, SOLID, ALKALI_METAL, 1, "2 8 18 8 1"),
		e(38, "Sr", "strontium", 0x5AED5A, SOLID, ALKALINE_EARTH_METAL, 2, "2 8 18 8 2"),
		e(39, "Y", "yttrium", 0x94FFFF, SOLID, TRANSITION_METAL, 3, "2 8 18 9 2"),
		e(40, "Zr", "zirconium", 0x94E0E0, SOLID, TRANSITION_METAL, 4, "2 8 18 10 2"),
		e(41, "Nb", "niobium", 0x7BC5CC, SOLID, TRANSITION_METAL, 5, "2 8 18 12 1"),
		e(42, "Mo", "molybdenum", 0x7FC8C8, SOLID, TRANSITION_METAL, 6, "2 8 18 13 1"),
		e(43, "Tc", "technetium", 0x79CDCD, SOLID, TRANSITION_METAL, 7, "2 8 18 13 2"),
		e(44, "Ru", "ruthenium", 0x6CDADA, SOLID, TRANSITION_METAL, 8, "2 8 18 15 1"),
		e(45, "Rh", "rhodium", 0x5ADCED, SOLID, TRANSITION_METAL, 9, "2 8 18 16 1"),
		e(46, "Pd", "palladium", 0x5ACEED, SOLID, TRANSITION_METAL, 10, "2 8 18 18"),
		e(47, "Ag", "silver", 0xC0C0C0, SOLID, TRANSITION_METAL, 11, "2 8 18 18 1"),
		e(48, "Cd", "cadmium", 0xFFD98F, SOLID, TRANSITION_METAL, 12, "2 8 18 18 2"),
		e(49, "In", "indium", 0xB8908F, SOLID, POST_TRANSITION_METAL, 13, "2 8 18 18 3"),
		e(50, "Sn", "tin", 0x9FB8B8, SOLID, POST_TRANSITION_METAL, 14, "2 8 18 18 4"),
		e(51, "Sb", "antimony", 0xB282C4, SOLID, METALLOID, 15, "2 8 18 18 5"),
		e(52, "Te", "tellurium", 0xEDAE5A, SOLID, METALLOID, 16, "2 8 18 18 6"),
		e(53, "I", "iodine", 0xED5AED, SOLID, HALOGEN, 17, "2 8 18 18 7"),
		e(54, "Xe", "xenon", 0x79BFCD, GAS, NOBLE_GAS, 18, "2 8 18 18 8"),
		e(55, "Cs", "caesium", 0xA861E6, SOLID, ALKALI_METAL, 1, "2 8 18 18 8 1"),
		e(56, "Ba", "barium", 0x5AED5A, SOLID, ALKALINE_EARTH_METAL, 2, "2 8 18 18 8 2"),
		e(57, "La", "lanthanum", 0x70D4FF, SOLID, LANTHANIDE, 0, "2 8 18 18 9 2"),
		e(58, "Ce", "cerium", 0xFFFFC7, SOLID, LANTHANIDE, 0, "2 8 18 19 9 2"),
		e(59, "Pr", "praseodymium", 0xD9FFC7, SOLID, LANTHANIDE, 0, "2 8 18 21 8 2"),
		e(60, "Nd", "neodymium", 0xC7FFC7, SOLID, LANTHANIDE, 0, "2 8 18 22 8 2"),
		e(61, "Pm", "promethium", 0xA3FFC7, SOLID, LANTHANIDE, 0, "2 8 18 23 8 2"),
		e(62, "Sm", "samarium", 0x8FFFC7, SOLID, LANTHANIDE, 0, "2 8 18 24 8 2"),
		e(63, "Eu", "europium", 0x61FFC7, SOLID, LANTHANIDE, 0, "2 8 18 25 8 2"),
		e(64, "Gd", "gadolinium", 0x5AEDC0, SOLID, LANTHANIDE, 0, "2 8 18 25 9 2"),
		e(65, "Tb", "terbium", 0x5AEDC5, SOLID, LANTHANIDE, 0, "2 8 18 27 8 2"),
		e(66, "Dy", "dysprosium", 0x5AEDC8, SOLID, LANTHANIDE, 0, "2 8 18 28 8 2"),
		e(67, "Ho", "holmium", 0x5AEDB4, SOLID, LANTHANIDE, 0, "2 8 18 29 8 2"),
		e(68, "Er", "erbium", 0x5AEDA4, SOLID, LANTHANIDE, 0, "2 8 18 30 8 2"),
		e(69, "Tm", "thulium", 0x5AED93, SOLID, LANTHANIDE, 0, "2 8 18 31 8 2"),
		e(70, "Yb", "ytterbium", 0x5AED85, SOLID, LANTHANIDE, 0, "2 8 18 32 8 2"),
		e(71, "Lu", "lutetium", 0x5AED79, SOLID, LANTHANIDE, 0, "2 8 18 32 9 2"),
		e(72, "Hf", "hafnium", 0x4DC2FF, SOLID, TRANSITION_METAL, 4, "2 8 18 32 10 2"),
		e(73, "Ta", "tantalum", 0x4DA6FF, SOLID, TRANSITION_METAL, 5, "2 8 18 32 11 2"),
		e(74, "W", "tungsten", 0x60B5E6, SOLID, TRANSITION_METAL, 6, "2 8 18 32 12 2"),
		e(75, "Re", "rhenium", 0x69B5DE, SOLID, TRANSITION_METAL, 7, "2 8 18 32 13 2"),
		e(76, "Os", "osmium", 0x6DABDA, SOLID, TRANSITION_METAL, 8, "2 8 18 32 14 2"),
		e(77, "Ir", "iridium", 0x62A9E4, SOLID, TRANSITION_METAL, 9, "2 8 18 32 15 2"),
		e(78, "Pt", "platinum", 0xD8D8E4, SOLID, TRANSITION_METAL, 10, "2 8 18 32 17 1"),
		e(79, "Au", "gold", 0xFFD123, SOLID, TRANSITION_METAL, 11, "2 8 18 32 18 1"),
		e(80, "Hg", "mercury", 0xB8B8D0, LIQUID, TRANSITION_METAL, 12, "2 8 18 32 18 2"),
		e(81, "Tl", "thallium", 0xC58782, SOLID, POST_TRANSITION_METAL, 13, "2 8 18 32 18 3"),
		e(82, "Pb", "lead", 0x9497AE, SOLID, POST_TRANSITION_METAL, 14, "2 8 18 32 18 4"),
		e(83, "Bi", "bismuth", 0xB87EC9, SOLID, POST_TRANSITION_METAL, 15, "2 8 18 32 18 5"),
		e(84, "Po", "polonium", 0xEDA95A, SOLID, METALLOID, 16, "2 8 18 32 18 6"),
		e(85, "At", "astatine", 0xBB958C, SOLID, HALOGEN, 17, "2 8 18 32 18 7"),
		e(86, "Rn", "radon", 0x7FB6C7, GAS, NOBLE_GAS, 18, "2 8 18 32 18 8"),
		e(87, "Fr", "francium", 0xB95AED, SOLID, ALKALI_METAL, 1, "2 8 18 32 18 8 1"),
		e(88, "Ra", "radium", 0x5AED5A, SOLID, ALKALINE_EARTH_METAL, 2, "2 8 18 32 18 8 2"),
		e(89, "Ac", "actinium", 0x70ABFA, SOLID, ACTINIDE, 0, "2 8 18 32 18 9 2"),
		e(90, "Th", "thorium", 0x5AC5ED, SOLID, ACTINIDE, 0, "2 8 18 32 18 10 2"),
		e(91, "Pa", "protactinium", 0x5AB6ED, SOLID, ACTINIDE, 0, "2 8 18 32 20 9 2"),
		e(92, "U", "uranium", 0x5AACED, SOLID, ACTINIDE, 0, "2 8 18 32 21 9 2"),
		e(93, "Np", "neptunium", 0x5AA3ED, SOLID, ACTINIDE, 0, "2 8 18 32 22 9 2"),
		e(94, "Pu", "plutonium", 0x5A97ED, SOLID, ACTINIDE, 0, "2 8 18 32 24 8 2"),
		e(95, "Am", "americium", 0x5A61ED, SOLID, ACTINIDE, 0, "2 8 18 32 25 8 2"),
		e(96, "Cm", "curium", 0x7D62E4, SOLID, ACTINIDE, 0, "2 8 18 32 25 9 2"),
		e(97, "Bk", "berkelium", 0x9661E6, SOLID, ACTINIDE, 0, "2 8 18 32 27 8 2"),
		e(98, "Cf", "californium", 0xB868DF, SOLID, ACTINIDE, 0, "2 8 18 32 28 8 2"),
		e(99, "Es", "einsteinium", 0xCF5FE8, SOLID, ACTINIDE, 0, "2 8 18 32 29 8 2"),
		e(100, "Fm", "fermium", 0xDF62E5, SOLID, ACTINIDE, 0, "2 8 18 32 30 8 2"),
		e(101, "Md", "mendelevium", 0xED5AE1, SOLID, ACTINIDE, 0, "2 8 18 32 31 8 2"),
		e(102, "No", "nobelium", 0xED5AC0, SOLID, ACTINIDE, 0, "2 8 18 32 32 8 2"),
		e(103, "Lr", "lawrencium", 0xED5AA5, SOLID, ACTINIDE, 0, "2 8 18 32 32 8 3"),
		e(104, "Rf", "rutherfordium", 0xED5A9A, SOLID, TRANSITION_METAL, 4, "2 8 18 32 32 10 2"),
		e(105, "Db", "dubnium", 0xED5A91, SOLID, TRANSITION_METAL, 5, "2 8 18 32 32 11 2"),
		e(106, "Sg", "seaborgium", 0xED5A88, SOLID, TRANSITION_METAL, 6, "2 8 18 32 32 12 2"),
		e(107, "Bh", "bohrium", 0xED5A7E, SOLID, TRANSITION_METAL, 7, "2 8 18 32 32 13 2"),
		e(108, "Hs", "hassium", 0xED5A77, SOLID, TRANSITION_METAL, 8, "2 8 18 32 32 14 2"),
		e(109, "Mt", "meitnerium", 0xED5A72, SOLID, TRANSITION_METAL, 9, "2 8 18 32 32 15 2"),
		e(110, "Ds", "darmstadtium", 0xED5A6F, SOLID, TRANSITION_METAL, 10, "2 8 18 32 32 16 2"),
		e(111, "Rg", "roentgenium", 0xED5A6C, SOLID, TRANSITION_METAL, 11, "2 8 18 32 32 17 2"),
		e(112, "Cn", "copernicium", 0xED5A6A, SOLID, TRANSITION_METAL, 12, "2 8 18 32 32 18 2"),
		e(113, "Nh", "nihonium", 0xED5A67, SOLID, POST_TRANSITION_METAL, 13, "2 8 18 32 32 18 3"),
		e(114, "Fl", "flerovium", 0xED5A65, SOLID, POST_TRANSITION_METAL, 14, "2 8 18 32 32 18 4"),
		e(115, "Mc", "moscovium", 0xED5A62, SOLID, POST_TRANSITION_METAL, 15, "2 8 18 32 32 18 5"),
		e(116, "Lv", "livermorium", 0xED5A60, SOLID, POST_TRANSITION_METAL, 16, "2 8 18 32 32 18 6"),
		e(117, "Ts", "tennessine", 0xED5A5D, SOLID, HALOGEN, 17, "2 8 18 32 32 18 7"),
		e(118, "Og", "oganesson", 0xED5A5B, GAS, NOBLE_GAS, 18, "2 8 18 32 32 18 8"));

	private static final Map<String, Element> BY_SYMBOL = new HashMap<>(), BY_ID = new HashMap<>();

	static {
		for (int i = 0; i < ELEMENTS.size(); i++) {
			Element element = ELEMENTS.get(i);
			if (element.number() != i + 1)
				throw new IllegalStateException(element.symbol() + " is out of order");
			BY_SYMBOL.put(element.symbol(), element);
			BY_ID.put(element.id(), element);
		}
	}

	private static Element e(int number, String symbol, String id, int colour, State state, Category category,
		int group, String shells) {
		return new Element(number, symbol, id, 0xFF000000 | colour, state, category, group,
			Arrays.stream(shells.split(" ")).map(Integer::valueOf).toList());
	}

	public static List<Element> all() {
		return ELEMENTS;
	}

	/** The element with this atomic number, from 1 to 118. */
	public static Element get(int number) {
		return ELEMENTS.get(number - 1);
	}

	@Nullable
	public static Element bySymbol(String symbol) {
		return BY_SYMBOL.get(symbol);
	}

	@Nullable
	public static Element byId(String id) {
		return BY_ID.get(id);
	}

	/** Each element's colour by its symbol, opaque, for the structural formulas. */
	public static Map<String, Integer> colours() {
		Map<String, Integer> colours = new LinkedHashMap<>();
		for (Element element : ELEMENTS)
			colours.put(element.symbol(), element.colour());
		return Map.copyOf(colours);
	}
}
