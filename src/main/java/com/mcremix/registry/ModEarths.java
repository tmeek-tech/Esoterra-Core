package com.mcremix.registry;

import static com.mcremix.McRemix.REGISTRATE;

import com.mcremix.earths.AnodeMetal;
import com.mcremix.earths.SacrificialAnodeBlock;
import com.mcremix.earths.SacrificialAnodeBlockEntity;
import com.mcremix.pockets.PocketKind;
import com.tterrag.registrate.util.entry.BlockEntityEntry;
import com.tterrag.registrate.util.entry.BlockEntry;
import com.tterrag.registrate.util.entry.ItemEntry;

import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.material.MapColor;

/**
 * The earths (0.122.0), the second stage of the goal of collecting every element (design/periodic-table.md, stage 2):
 * potassium, magnesium, calcium, strontium, barium, boron and beryllium, the metals hidden in what chemists once
 * called earths and alkalis, which no fire could part from their oxygen until Humphry Davy put a current through them
 * in 1807 and 1808.
 * <ul>
 * <li><b>Magnesium</b> comes out of the sea: salt water boiled for its salt leaves bittern, slaked lime stirred into
 * bittern brings down magnesium hydroxide, hydrochloric acid makes that the chloride, and the chloride melted Hot is
 * split by an Electrolyser, as Dow's seawater plant made it from 1941.</li>
 * <li><b>Calcium</b> comes from limestone, calcite or chalk dissolved in hydrochloric acid, and its chloride split the
 * same way.</li>
 * <li><b>Barium</b> and <b>strontium</b> come from barite and celestine, out of crystal pockets in red sandstone and in
 * limestone: fired Searing, the fire's carbon takes their oxygen and leaves the sulfides, which hydrochloric
 * acid turns into chlorides for the Electrolyser, giving off hydrogen sulfide.</li>
 * <li><b>Potassium</b> comes from sylvite, a red seam near the top of the rock salt beds: molten sodium run over it in a
 * Steel Furnace at Searing takes its chlorine and boils its potassium off, which a steel condenser turns into molten
 * potassium.</li>
 * <li><b>Boron</b> comes from boron oxide fired with magnesium, as Henri Moissan made it, and washed in acid.</li>
 * <li><b>Beryllium</b> comes from emerald, which is beryl: fused with soda ash at Blazing, leached, turned into the
 * fluoride with hydrofluoric acid, and reduced with molten magnesium into pebbles.</li>
 * </ul>
 * Magnesium and zinc also make {@link SacrificialAnodeBlock sacrificial anodes}, which corrode so the iron and steel
 * they are bolted to doesn't. Models, textures, recipes, tags and text come from tools/gen_earths.py and
 * tools/art_earths.py.
 */
public class ModEarths {
	// ------------------------------------------------------------------------------------------------ minerals

	/** Potassium chloride, salmon-red cubes high in rock salt beds: molten sodium in a Steel Furnace frees its potassium. */
	public static final ItemEntry<Item> SYLVITE = item("sylvite");
	/** Barium sulfate, heavy cream blades grown into roses, out of crystal pockets in red sandstone: fired Searing, it leaves barium sulfide. */
	public static final ItemEntry<Item> BARITE = ModPockets.mineral(PocketKind.BARITE);
	/** Strontium sulfate, pale blue blades out of crystal pockets in limestone: fired Searing, it leaves strontium sulfide. */
	public static final ItemEntry<Item> CELESTINE = ModPockets.mineral(PocketKind.CELESTINE);

	// ------------------------------------------------------------------------------------------------ the chlorides

	/** What slaked lime brings down out of bittern: a soft white powder, milk of magnesia. */
	public static final ItemEntry<Item> MAGNESIUM_HYDROXIDE = item("magnesium_hydroxide");
	/** White flakes, out of magnesium hydroxide and hydrochloric acid: melted Hot, the Electrolyser splits it. */
	public static final ItemEntry<Item> MAGNESIUM_CHLORIDE = item("magnesium_chloride");
	/** White lumps that pull water out of the air, out of limestone and hydrochloric acid. */
	public static final ItemEntry<Item> CALCIUM_CHLORIDE = item("calcium_chloride");
	/** Barite fired Searing, the fire's carbon taking its oxygen: grey lumps that glow faintly after light. */
	public static final ItemEntry<Item> BARIUM_SULFIDE = item("barium_sulfide");
	public static final ItemEntry<Item> BARIUM_CHLORIDE = item("barium_chloride");
	/** Celestine fired Searing, as barite is. */
	public static final ItemEntry<Item> STRONTIUM_SULFIDE = item("strontium_sulfide");
	public static final ItemEntry<Item> STRONTIUM_CHLORIDE = item("strontium_chloride");

	// ------------------------------------------------------------------------------------------------ boron

	/** Boron oxide fired with magnesium: brown boron caked with magnesia, which acid washes away. */
	public static final ItemEntry<Item> CRUDE_BORON = item("crude_boron");
	/** Boron, a brown powder, as Moissan's boron was. */
	public static final ItemEntry<Item> BORON = item("boron");

	// ------------------------------------------------------------------------------------------------ beryllium

	/** Emerald fused with soda ash at Blazing and quenched: a glassy green frit that water leaches. */
	public static final ItemEntry<Item> BERYL_FRIT = item("beryl_frit");
	public static final ItemEntry<Item> BERYLLIUM_HYDROXIDE = item("beryllium_hydroxide");
	public static final ItemEntry<Item> BERYLLIUM_FLUORIDE = item("beryllium_fluoride");
	/** What molten magnesium leaves of beryllium fluoride besides the beryllium: sulfuric acid takes its fluorine back. */
	public static final ItemEntry<Item> MAGNESIUM_FLUORIDE = item("magnesium_fluoride");
	/** Beryllium, as the magnesium reduction leaves it: grey pebbles, light and hard. */
	public static final ItemEntry<Item> BERYLLIUM_PEBBLES = item("beryllium_pebbles");

	// ------------------------------------------------------------------------------------------------ the metals

	/** Light and bright, and it burns with a white light too bright to look at. */
	public static final ItemEntry<Item> MAGNESIUM_INGOT = item("magnesium_ingot");
	public static final ItemEntry<Item> MAGNESIUM_NUGGET = item("magnesium_nugget");
	public static final BlockEntry<Block> MAGNESIUM_BLOCK = block("magnesium_block", MapColor.METAL, 3f);

	/** Soft and silver, dulling white in the air. */
	public static final ItemEntry<Item> CALCIUM_INGOT = item("calcium_ingot");
	public static final ItemEntry<Item> CALCIUM_NUGGET = item("calcium_nugget");
	public static final BlockEntry<Block> CALCIUM_BLOCK = block("calcium_block", MapColor.QUARTZ, 2f);

	/** Soft and silver, yellowing in the air. */
	public static final ItemEntry<Item> STRONTIUM_INGOT = item("strontium_ingot");
	public static final ItemEntry<Item> STRONTIUM_NUGGET = item("strontium_nugget");
	public static final BlockEntry<Block> STRONTIUM_BLOCK = block("strontium_block", MapColor.SAND, 2f);

	/** Soft and silver with a faint gold cast, greying in the air. */
	public static final ItemEntry<Item> BARIUM_INGOT = item("barium_ingot");
	public static final ItemEntry<Item> BARIUM_NUGGET = item("barium_nugget");
	public static final BlockEntry<Block> BARIUM_BLOCK = block("barium_block", MapColor.COLOR_LIGHT_GRAY, 2f);

	// ------------------------------------------------------------------------------------------------ anodes

	public static final BlockEntry<SacrificialAnodeBlock> MAGNESIUM_ANODE = anode("magnesium_anode",
		AnodeMetal.MAGNESIUM, MapColor.METAL);
	public static final BlockEntry<SacrificialAnodeBlock> ZINC_ANODE = anode("zinc_anode", AnodeMetal.ZINC,
		MapColor.GLOW_LICHEN);

	public static final BlockEntityEntry<SacrificialAnodeBlockEntity> ANODE_BE = REGISTRATE
		.blockEntity("sacrificial_anode", SacrificialAnodeBlockEntity::new)
		.validBlocks(MAGNESIUM_ANODE, ZINC_ANODE)
		.register();

	private static ItemEntry<Item> item(String id) {
		return REGISTRATE.item(id, Item::new).register();
	}

	/** Nine ingots of a metal, mined as an iron block is. */
	private static BlockEntry<Block> block(String id, MapColor colour, float hardness) {
		return REGISTRATE.block(id, Block::new)
			.initialProperties(() -> Blocks.IRON_BLOCK)
			.properties(p -> p.mapColor(colour).requiresCorrectToolForDrops().strength(hardness, 6f)
				.sound(SoundType.METAL))
			.simpleItem()
			.register();
	}

	private static BlockEntry<SacrificialAnodeBlock> anode(String id, AnodeMetal metal, MapColor colour) {
		return REGISTRATE.block(id, p -> new SacrificialAnodeBlock(p, metal))
			.initialProperties(() -> Blocks.IRON_BLOCK)
			.properties(p -> p.mapColor(colour).strength(1.5f, 6f).sound(SoundType.METAL).noOcclusion()
				.forceSolidOff())
			.addLayer(() -> RenderType::cutoutMipped)
			.simpleItem()
			.register();
	}

	public static void register() {
	}
}
