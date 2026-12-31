package com.mcremix.registry;

import static com.mcremix.McRemix.REGISTRATE;

import org.patryk3211.powergrid.electricity.basinheater.BasinHeaterBlock;
import org.patryk3211.powergrid.electricity.basinheater.BasinHeaterBlockEntity;

import com.mcremix.hardmetals.ElementHeaterBlock;
import com.mcremix.hardmetals.ElementHeaterBlockEntity;
import com.mcremix.hardmetals.ManganeseNoduleBlock;
import com.mcremix.hardmetals.SinteringClampBlock;
import com.mcremix.hardmetals.SinteringClampBlockEntity;
import com.mcremix.pockets.PocketKind;
import com.simibubi.create.api.boiler.BoilerHeater;
import com.simibubi.create.foundation.data.SharedProperties;
import com.tterrag.registrate.util.entry.BlockEntityEntry;
import com.tterrag.registrate.util.entry.BlockEntry;
import com.tterrag.registrate.util.entry.ItemEntry;

import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

/**
 * The element goal's sixth stage (0.127.0; design/periodic-table.md): the hard metals, fluorine, chromium, manganese,
 * cobalt, nickel, molybdenum, tungsten and rhenium, on the picks of cards 52 to 59.
 * <ul>
 * <li><b>Chromium</b> from chromite, in seams through the deep layered rock: roasted with soda ash into yellow sodium
 * chromate, sulfur turns that to green chromium oxide, and thermite frees the metal as a button.</li>
 * <li><b>Manganese</b> from the nodules on the deep ocean floors (card 58), leached in sulfuric acid, brought down as
 * its pink carbonate, fired to its oxide and freed by thermite; one nodule in four leaves a <b>cobalt</b> residue, as
 * the Mond process does, whose cobalt is leached, fired to its oxide and reduced by hydrogen at Blazing.</li>
 * <li><b>Nickel</b> from pentlandite, in pods at the base of the same rock: roasted, reduced by hydrogen to crude nickel,
 * carried off as nickel carbonyl by carbon monoxide in a vat (card 53) and laid down pure on pellets in a Steel
 * Furnace. Escaping carbonyl is a slow, hard poison (card 54). Nickel holds fluorine, so it makes pipes, pumps, tanks
 * and vats, and nickel with a quarter of chromium is nichrome.</li>
 * <li><b>Molybdenum</b> and <b>rhenium</b> from molybdenite, out of crystal pockets: roasted, its rhenium goes off
 * in the fumes, scrubbed out by water in a vat; hydrogen at Blazing reduces both.</li>
 * <li><b>Tungsten</b> from wolframite, out of crystal pockets: fused with soda ash, the acid brings down its
 * yellow oxide, hydrogen at Blazing reduces it to powder, and the powder, pressed into a bar, is sintered by a heavy
 * current in a {@link SinteringClampBlock Sintering Clamp} (card 56), as molybdenum is.</li>
 * <li><b>Fluorine</b>, split from potassium bifluoride in hydrofluoric acid by the Electrolyser in a nickel vat, eats
 * any other pipe, pump or tank (card 55), and is bottled in a Nickel Cylinder.</li>
 * <li>Their uses (card 6's table, card 52's pick): the {@link ElementHeaterBlock Nichrome Heater}, Searing in plain air,
 * and the Tungsten Heater, Blazing in argon, while Power Grid's iron-wound heaters stop at Hot.</li>
 * </ul>
 * Models, textures, recipes, tags and text come from tools/gen_hard_metals.py and tools/art_hard_metals.py; the
 * liquors and gases are {@link com.mcremix.fluids.Chemical}s, nickel and nichrome {@link com.mcremix.fluids.MoltenMetal}s.
 */
public class ModHardMetals {
	// ------------------------------------------------------------------------------------------------ the minerals

	/** Chromium's ore, black and a little shiny: chromium iron oxide, in seams through the deep layered rock. */
	public static final ItemEntry<Item> CHROMITE = item("chromite");
	/** Nickel's ore, a bronze-yellow nickel iron sulfide, in pods at the base of the deep layered rock. */
	public static final ItemEntry<Item> PENTLANDITE = item("pentlandite");
	/** Molybdenum's ore, soft greasy grey leaves of its sulfide, out of crystal pockets. */
	public static final ItemEntry<Item> MOLYBDENITE = ModPockets.mineral(PocketKind.MOLYBDENITE);
	/** Tungsten's ore, black blades of iron manganese tungstate, out of crystal pockets. */
	public static final ItemEntry<Item> WOLFRAMITE = ModPockets.mineral(PocketKind.WOLFRAMITE);
	/** Manganese nodules on a deep ocean floor: a block of one to three, each its own item (card 58). */
	public static final BlockEntry<ManganeseNoduleBlock> MANGANESE_NODULE = REGISTRATE
		.block("manganese_nodule", ManganeseNoduleBlock::new)
		.properties(p -> p.mapColor(MapColor.COLOR_BLACK).strength(0f).sound(SoundType.STONE).noCollission()
			.noOcclusion().offsetType(BlockBehaviour.OffsetType.XZ).pushReaction(PushReaction.DESTROY))
		.simpleItem()
		.register();

	// ------------------------------------------------------------------------------------------------ chromium

	/** Chromite roasted with soda ash in air: its chromium turned to yellow sodium chromate. */
	public static final ItemEntry<Item> SODIUM_CHROMATE = item("sodium_chromate");
	/** Chromium oxide, the green of a pigment named for it. */
	public static final ItemEntry<Item> CHROMIUM_OXIDE = item("chromium_oxide");
	public static final ItemEntry<Item> CHROMIUM_THERMITE = item("chromium_thermite");
	public static final ItemEntry<Item> CHROMIUM_BUTTON = item("chromium_button");

	// ------------------------------------------------------------------------------------------------ manganese and cobalt

	/** Manganese carbonate, pink: brought down out of the nodules' liquor by soda ash. */
	public static final ItemEntry<Item> MANGANESE_CARBONATE = item("manganese_carbonate");
	/** The carbonate fired: a brown-black oxide. */
	public static final ItemEntry<Item> MANGANESE_OXIDE = item("manganese_oxide");
	public static final ItemEntry<Item> MANGANESE_THERMITE = item("manganese_thermite");
	public static final ItemEntry<Item> MANGANESE_BUTTON = item("manganese_button");
	/** What carbon monoxide leaves of crude nickel, and what a nodule now and then leaves undissolved: cobalt. */
	public static final ItemEntry<Item> COBALT_RESIDUE = item("cobalt_residue");
	/** Cobalt carbonate, a rose-violet powder. */
	public static final ItemEntry<Item> COBALT_CARBONATE = item("cobalt_carbonate");
	/** The carbonate fired: black cobalt oxide, which colours glass the blue named for it. */
	public static final ItemEntry<Item> COBALT_OXIDE = item("cobalt_oxide");
	public static final ItemEntry<Item> COBALT_POWDER = item("cobalt_powder");

	// ------------------------------------------------------------------------------------------------ nickel

	/** Pentlandite roasted: green-black nickel oxide, its sulfur gone off as sulfur dioxide. */
	public static final ItemEntry<Item> NICKEL_CALCINE = item("nickel_calcine");
	/** The calcine reduced by hydrogen: nickel still with its iron, copper and cobalt in it. */
	public static final ItemEntry<Item> CRUDE_NICKEL = item("crude_nickel");
	/** Pure nickel laid down out of its carbonyl, layer on layer, as round as a pea. */
	public static final ItemEntry<Item> NICKEL_PELLET = item("nickel_pellet");
	public static final ItemEntry<Item> NICKEL_NUGGET = item("nickel_nugget");
	public static final ItemEntry<Item> NICKEL_INGOT = item("nickel_ingot");
	public static final ItemEntry<Item> NICKEL_SHEET = item("nickel_sheet");
	public static final BlockEntry<Block> NICKEL_BLOCK = REGISTRATE.block("nickel_block", Block::new)
		.initialProperties(() -> Blocks.IRON_BLOCK)
		.properties(p -> p.mapColor(MapColor.COLOR_LIGHT_GRAY).requiresCorrectToolForDrops().strength(5f, 6f)
			.sound(SoundType.METAL))
		.simpleItem()
		.register();
	/** Nickel with a quarter of chromium: it holds a bright glow in air for years, as no iron wire does. */
	public static final ItemEntry<Item> NICHROME_INGOT = item("nichrome_ingot");
	public static final ItemEntry<Item> NICHROME_WIRE = item("nichrome_wire");
	/** Nichrome wire wound on a fire brick: a Nichrome Heater's element. */
	public static final ItemEntry<Item> NICHROME_COIL = item("nichrome_coil");

	// ------------------------------------------------------------------------------------------------ molybdenum, rhenium and tungsten

	/** Molybdenite roasted: pale molybdenum oxide; its rhenium went off in the fumes. */
	public static final ItemEntry<Item> MOLYBDENUM_OXIDE = item("molybdenum_oxide");
	public static final ItemEntry<Item> MOLYBDENUM_POWDER = item("molybdenum_powder");
	public static final ItemEntry<Item> PRESSED_MOLYBDENUM_BAR = item("pressed_molybdenum_bar");
	public static final ItemEntry<Item> MOLYBDENUM_BAR = item("molybdenum_bar");
	/** Ammonium perrhenate, white crystals out of the scrubbed fumes. */
	public static final ItemEntry<Item> AMMONIUM_PERRHENATE = item("ammonium_perrhenate");
	public static final ItemEntry<Item> RHENIUM_POWDER = item("rhenium_powder");
	/** Wolframite fused with soda ash: sodium tungstate, white. */
	public static final ItemEntry<Item> SODIUM_TUNGSTATE = item("sodium_tungstate");
	/** Tungsten oxide, lemon yellow, brought down by acid. */
	public static final ItemEntry<Item> TUNGSTEN_OXIDE = item("tungsten_oxide");
	public static final ItemEntry<Item> TUNGSTEN_POWDER = item("tungsten_powder");
	public static final ItemEntry<Item> PRESSED_TUNGSTEN_BAR = item("pressed_tungsten_bar");
	public static final ItemEntry<Item> TUNGSTEN_BAR = item("tungsten_bar");
	/** Tungsten drawn into fine wire and wound: a Tungsten Heater's element, and what mends a burnt-out one. */
	public static final ItemEntry<Item> TUNGSTEN_FILAMENT = item("tungsten_filament");

	// ------------------------------------------------------------------------------------------------ fluorine

	/** Potassium fluoride, white: molten potassium and hydrofluoric acid. */
	public static final ItemEntry<Item> POTASSIUM_FLUORIDE = item("potassium_fluoride");
	/** A small nickel bottle, the only thing that holds fluorine. */
	public static final ItemEntry<Item> NICKEL_CYLINDER = item("nickel_cylinder");
	/** A Nickel Cylinder with fluorine sealed in it, and empty again once that is used. */
	public static final ItemEntry<Item> FLUORINE_CYLINDER = REGISTRATE.item("fluorine_cylinder", Item::new)
		.properties(p -> p.craftRemainder(NICKEL_CYLINDER.get())).register();

	// ------------------------------------------------------------------------------------------------ their uses

	public static final BlockEntry<ElementHeaterBlock> NICHROME_HEATER = heater("nichrome_heater", false);
	public static final BlockEntry<ElementHeaterBlock> TUNGSTEN_HEATER = heater("tungsten_heater", true);

	public static final BlockEntityEntry<ElementHeaterBlockEntity> ELEMENT_HEATER_BE = REGISTRATE
		.blockEntity("element_heater", ElementHeaterBlockEntity::new)
		.validBlocks(NICHROME_HEATER, TUNGSTEN_HEATER)
		.register();

	public static final BlockEntry<SinteringClampBlock> SINTERING_CLAMP = REGISTRATE
		.block("sintering_clamp", SinteringClampBlock::new)
		.initialProperties(SharedProperties::softMetal)
		.properties(p -> p.mapColor(MapColor.COLOR_ORANGE).sound(SoundType.COPPER).requiresCorrectToolForDrops()
			.strength(3f, 6f).noOcclusion()
			.lightLevel(state -> state.getValue(SinteringClampBlock.LIT) ? 13 : 0))
		.addLayer(() -> RenderType::cutout)
		.simpleItem()
		.register();

	public static final BlockEntityEntry<SinteringClampBlockEntity> SINTERING_CLAMP_BE = REGISTRATE
		.blockEntity("sintering_clamp", SinteringClampBlockEntity::new)
		.validBlocks(SINTERING_CLAMP)
		.register();

	private static ItemEntry<Item> item(String id) {
		return REGISTRATE.item(id, Item::new).register();
	}

	/**
	 * A heater as Power Grid registers its basin heater: soft metal, lit by its heat, its model cut out where its coil
	 * glows, and a boiler's heat source by the same rule as Power Grid's (kindled 1, seething 2).
	 */
	private static BlockEntry<ElementHeaterBlock> heater(String id, boolean tungsten) {
		return REGISTRATE.block(id, tungsten ? ElementHeaterBlock::tungsten : ElementHeaterBlock::nichrome)
			.initialProperties(SharedProperties::softMetal)
			.properties(p -> p.mapColor(MapColor.METAL).sound(SoundType.NETHERITE_BLOCK).noOcclusion()
				.lightLevel(ModHardMetals::heaterLight))
			.addLayer(() -> RenderType::cutout)
			.onRegister(block -> BoilerHeater.REGISTRY.register(block, BasinHeaterBlockEntity::boilerHeater))
			.simpleItem()
			.register();
	}

	/** Power Grid's basin heater's light: dark till it kindles, 12 kindled, 15 seething; a burnt-out one dark. */
	private static int heaterLight(BlockState state) {
		if (state.hasProperty(ElementHeaterBlock.BURNT) && state.getValue(ElementHeaterBlock.BURNT))
			return 0;
		return switch (state.getValue(BasinHeaterBlock.HEAT_LEVEL)) {
			case KINDLED -> 12;
			case SEETHING -> 15;
			default -> 0;
		};
	}

	/** Loads the class, so that its entries are registered in this order. */
	public static void register() {
	}
}
