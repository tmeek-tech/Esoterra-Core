package com.mcremix.registry;

import static com.mcremix.McRemix.REGISTRATE;

import com.mcremix.client.CrystalPullerRenderer;
import com.mcremix.silicon.CrystalPullerBlock;
import com.mcremix.silicon.CrystalPullerBlockEntity;
import com.mcremix.silicon.CrystalPullerHeadBlock;
import com.mcremix.silicon.CrystalPullerHeadBlockEntity;
import com.simibubi.create.api.stress.BlockStressValues;
import com.simibubi.create.content.processing.sequenced.SequencedAssemblyItem;
import com.tterrag.registrate.util.entry.BlockEntityEntry;
import com.tterrag.registrate.util.entry.BlockEntry;
import com.tterrag.registrate.util.entry.ItemEntry;

import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

/**
 * Silicon wafers grown and made as real ones are (0.116.0, Taran, 2026-12-10: "make a more realistic recipe chain for
 * silicon wafers and add p and n type doping. Give etched wafers a shiny rainbow texture"), on the picks of the nine
 * cards that came with it. 0.40.0's polysilicon is no longer cast into an ingot: a Crystal Puller melts it with a
 * dopant in a quartz crucible and draws a single crystal out of the melt, a P-type boule with boron or an N-type one
 * with phosphorus. A saw slices a boule into wafers, which are lapped with alumina grit, etched clean with caustic
 * soda and polished on one assembly line. Diodes and transistors are built of P and N dies by their junctions, and
 * solar cells of whole P and N wafers; chips and static induction transistors on etched dies, from wafers fired to grow
 * their oxide, then coated in photoresist, exposed through a photomask, developed in caustic soda and etched in
 * hydrofluoric acid, three layers over, which leaves the rainbow sheen of a patterned wafer. Since 0.119.0 (Taran,
 * 2026-12-10: "make components crafted with dies cut from wafers instead of using the whole wafer") a saw dices a
 * polished or etched wafer into the four whole dies inside its rim, and a gold blade, too soft for stone, is too soft
 * for silicon ({@link com.mcremix.sawing.SawBlades#SAWN_AS_STONE}).
 * <p>
 * The dopants: borax, which turns up crushing the rock salt under deserts, turned to boric acid with sulfuric acid and
 * fired into boron oxide; and red phosphorus, driven out of bone meal, quartz and coke in the Arc Furnace as it first
 * was in 1888. Hydrofluoric acid is fluorite, which crushing galena or sphalerite turns up, with sulfuric acid; it eats
 * glass. Its fluids, and photoresist, are in {@link com.mcremix.fluids.Chemical}; recipes, models, textures and text
 * come from tools/gen_silicon.py and tools/art_silicon.py.
 */
public class ModSilicon {
	// ---------------------------------------------------------------------------------------------- dopants

	/** Tincal: chalky crystals of sodium borate from the dried-up seas that left the rock salt. */
	public static final ItemEntry<Item> BORAX = REGISTRATE.item("borax", Item::new).register();
	/** Borax worked with sulfuric acid: white flakes that fire into boron oxide. */
	public static final ItemEntry<Item> BORIC_ACID = REGISTRATE.item("boric_acid", Item::new).register();
	/** Boric acid fired dry: a clear glassy lump, and the boron that makes silicon P-type. */
	public static final ItemEntry<Item> BORON_OXIDE = REGISTRATE.item("boron_oxide", Item::new).register();
	/** Bone meal, quartz and coke bound with pitch by a press, for the Arc Furnace to drive the phosphorus out of. */
	public static final ItemEntry<Item> PHOSPHATE_BRIQUETTE = REGISTRATE.item("phosphate_briquette", Item::new).register();
	/** Phosphorus condensed out of the Arc Furnace's fumes, the safe red kind: what makes silicon N-type. */
	public static final ItemEntry<Item> RED_PHOSPHORUS = REGISTRATE.item("red_phosphorus", Item::new).register();
	/** Fluorspar, purple cubes out of the lead and zinc veins: with sulfuric acid, hydrofluoric acid. */
	public static final ItemEntry<Item> FLUORITE = REGISTRATE.item("fluorite", Item::new).register();

	// ---------------------------------------------------------------------------------------------- the crystal

	/** Quartz fused into a pot by the Arc Furnace: a charge is melted in one, and it cracks as it cools after. */
	public static final ItemEntry<Item> QUARTZ_CRUCIBLE = REGISTRATE.item("quartz_crucible", Item::new)
		.properties(p -> p.stacksTo(16)).register();
	/** A single crystal of boron-doped silicon drawn from the melt. */
	public static final ItemEntry<Item> P_TYPE_BOULE = REGISTRATE.item("p_type_boule", Item::new)
		.properties(p -> p.stacksTo(16)).register();
	/** A single crystal of phosphorus-doped silicon drawn from the melt. */
	public static final ItemEntry<Item> N_TYPE_BOULE = REGISTRATE.item("n_type_boule", Item::new)
		.properties(p -> p.stacksTo(16)).register();

	// ---------------------------------------------------------------------------------------------- wafers

	/** A slice off a P-type boule, dull and scored by the saw. */
	public static final ItemEntry<Item> SAWN_P_TYPE_WAFER = REGISTRATE.item("sawn_p_type_wafer", Item::new).register();
	/** A slice off an N-type boule, dull and scored by the saw. */
	public static final ItemEntry<Item> SAWN_N_TYPE_WAFER = REGISTRATE.item("sawn_n_type_wafer", Item::new).register();
	public static final ItemEntry<SequencedAssemblyItem> INCOMPLETE_P_TYPE_WAFER = REGISTRATE
		.item("incomplete_p_type_wafer", SequencedAssemblyItem::new).register();
	public static final ItemEntry<SequencedAssemblyItem> INCOMPLETE_N_TYPE_WAFER = REGISTRATE
		.item("incomplete_n_type_wafer", SequencedAssemblyItem::new).register();
	/** Lapped, etched and polished: a mirror of P-type silicon, its flats cut as real ones were. */
	public static final ItemEntry<Item> P_TYPE_WAFER = REGISTRATE.item("p_type_wafer", Item::new).register();
	/** Lapped, etched and polished: a mirror of N-type silicon, its flats cut as real ones were. */
	public static final ItemEntry<Item> N_TYPE_WAFER = REGISTRATE.item("n_type_wafer", Item::new).register();
	/** A polished wafer fired Searing in air, its face grown over with a film of oxide the colour of its thickness. */
	public static final ItemEntry<Item> OXIDIZED_WAFER = REGISTRATE.item("oxidized_wafer", Item::new).register();
	/** A glass plate with the pattern of a chip's layer on it, laid over each wafer and kept. */
	public static final ItemEntry<Item> PHOTOMASK = REGISTRATE.item("photomask", Item::new)
		.properties(p -> p.stacksTo(16)).register();
	public static final ItemEntry<SequencedAssemblyItem> INCOMPLETE_ETCHED_WAFER = REGISTRATE
		.item("incomplete_etched_wafer", SequencedAssemblyItem::new).register();
	/** Three layers of a chip etched into its oxide: the grid of dies throws back the light in a rainbow. */
	public static final ItemEntry<Item> ETCHED_WAFER = REGISTRATE.item("etched_wafer", Item::new).register();

	// ---------------------------------------------------------------------------------------------- dies

	/** A square of P-type silicon sawn out of a polished wafer, four to a wafer: half a diode, a layer of a transistor. */
	public static final ItemEntry<Item> P_TYPE_DIE = REGISTRATE.item("p_type_die", Item::new).register();
	/** A square of N-type silicon sawn out of a polished wafer, four to a wafer: half a diode, a layer of a transistor. */
	public static final ItemEntry<Item> N_TYPE_DIE = REGISTRATE.item("n_type_die", Item::new).register();
	/** One chip sawn out of an etched wafer, four to a wafer, its bond pads round its edge: an IC's or an SIT's. */
	public static final ItemEntry<Item> ETCHED_DIE = REGISTRATE.item("etched_die", Item::new).register();

	// ---------------------------------------------------------------------------------------------- the Crystal Puller

	/**
	 * The Crystal Puller (the crystal growth card's pick): the furnace, which comes with its pull chamber on top. It glows
	 * through its viewport while its charge is molten.
	 */
	public static final BlockEntry<CrystalPullerBlock> CRYSTAL_PULLER = REGISTRATE
		.block("crystal_puller", CrystalPullerBlock::new)
		.initialProperties(() -> Blocks.IRON_BLOCK)
		.properties(p -> p.mapColor(MapColor.COLOR_GRAY).sound(SoundType.METAL).strength(3f, 8f).noOcclusion()
			.pushReaction(PushReaction.BLOCK).requiresCorrectToolForDrops()
			.lightLevel(state -> state.getValue(CrystalPullerBlock.LIT) ? 9 : 0))
		.addLayer(() -> RenderType::cutout)
		.simpleItem()
		.register();

	/** The pull chamber and pull head on a Crystal Puller's furnace; it comes and goes with it and is no item. */
	public static final BlockEntry<CrystalPullerHeadBlock> CRYSTAL_PULLER_HEAD = REGISTRATE
		.block("crystal_puller_head", CrystalPullerHeadBlock::new)
		.initialProperties(() -> Blocks.IRON_BLOCK)
		.properties(p -> p.mapColor(MapColor.COLOR_GRAY).sound(SoundType.METAL).strength(3f, 8f).noOcclusion()
			.pushReaction(PushReaction.BLOCK).requiresCorrectToolForDrops())
		.addLayer(() -> RenderType::cutout)
		.onRegister(block -> BlockStressValues.IMPACTS.register(block, () -> CrystalPullerHeadBlockEntity.IMPACT))
		.register();

	public static final BlockEntityEntry<CrystalPullerBlockEntity> CRYSTAL_PULLER_BE = REGISTRATE
		.blockEntity("crystal_puller", CrystalPullerBlockEntity::new)
		.validBlocks(CRYSTAL_PULLER)
		.renderer(() -> CrystalPullerRenderer::new)
		.register();

	public static final BlockEntityEntry<CrystalPullerHeadBlockEntity> CRYSTAL_PULLER_HEAD_BE = REGISTRATE
		.blockEntity("crystal_puller_head", CrystalPullerHeadBlockEntity::new)
		.validBlocks(CRYSTAL_PULLER_HEAD)
		.register();

	public static void register() {
	}
}
