package com.mcremix.registry;

import static com.mcremix.McRemix.REGISTRATE;

import com.mcremix.client.CupelRenderer;
import com.mcremix.cupel.BismuthCrystalBlock;
import com.mcremix.cupel.CupelBlock;
import com.mcremix.cupel.CupelBlockEntity;
import com.mcremix.pockets.PocketKind;
import com.simibubi.create.foundation.data.SharedProperties;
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
 * The old metals (0.121.0), the first stage of the goal of collecting every element (design/periodic-table.md, stage
 * 1): silver, mercury, antimony, arsenic and bismuth, all known since antiquity or the Middle Ages, and each won from
 * something the world already holds.
 * <ul>
 * <li><b>Silver</b> rides in the lead galena gives, as it does in real galena: molten lead poured into a bone-ash
 * {@link CupelBlockEntity Cupel} on something Searing soaks away into it as litharge and leaves a bead of silver,
 * which flashes bright as the last lead goes.</li>
 * <li><b>Mercury</b> comes from cinnabar, vermilion crystals in the sulfur crusts round deep lava. Roasted, it gives
 * off mercury vapour into the Furnace's tank, which a steel condenser turns into liquid mercury; what has no room
 * escapes as a poison cloud.</li>
 * <li><b>Arsenic</b> comes from arsenopyrite, out of crystal pockets: roasted into hematite, it gives off white
 * arsenic fumes, which a steel condenser settles out as white arsenic, and white arsenic fired Hot leaves grey
 * arsenic.</li>
 * <li><b>Antimony</b> comes from stibnite, out of crystal pockets: melted with iron in a crucible, the iron takes its
 * sulfur, as in the old precipitation process, and the antimony is cast.</li>
 * <li><b>Bismuth</b> comes native, out of crystal pockets: it melts Warm, casts into ingots, and left to set slowly in a
 * basin grows a stair-stepped crystal under a rainbow skin of oxide.</li>
 * </ul>
 * Models, textures, recipes, tags and text come from tools/gen_old_metals.py and tools/art_old_metals.py.
 */
public class ModOldMetals {
	// ------------------------------------------------------------------------------------------------ minerals

	/** Mercury sulfide, vermilion: the ore of the sulfur crusts round deep lava ({@link com.mcremix.ores.Mineral#CINNABAR}). */
	public static final ItemEntry<Item> CINNABAR = item("cinnabar");
	/** Iron arsenic sulfide, silver-white crystals out of crystal pockets: roasted Hot into hematite and white arsenic fumes. */
	public static final ItemEntry<Item> ARSENOPYRITE = ModPockets.mineral(PocketKind.ARSENOPYRITE);
	/** Antimony sulfide, steel-grey blades out of crystal pockets: melted with iron, it gives up its antimony. */
	public static final ItemEntry<Item> STIBNITE = ModPockets.mineral(PocketKind.STIBNITE);
	/** Bismuth as the ground made it, pinkish silver, out of crystal pockets: it only needs melting, Warm. */
	public static final ItemEntry<Item> NATIVE_BISMUTH = ModPockets.mineral(PocketKind.NATIVE_BISMUTH);

	// ------------------------------------------------------------------------------------------------ arsenic

	/** Arsenic trioxide, a heavy white powder, settled out of arsenic fumes by a steel condenser. */
	public static final ItemEntry<Item> WHITE_ARSENIC = item("white_arsenic");
	/** Grey arsenic, brittle steel-grey crystals: what white arsenic leaves fired Hot, the fire's carbon taking its oxygen. */
	public static final ItemEntry<Item> ARSENIC = item("arsenic");

	// ------------------------------------------------------------------------------------------------ the cupel

	/** Burnt bones, white and chalky: what a cupel is pressed from, as assayers' cupels always were. */
	public static final ItemEntry<Item> BONE_ASH = item("bone_ash");
	/** A cupel soaked through with litharge: crushed, it gives back some of its bone ash, but not the lead. */
	public static final ItemEntry<Item> SPENT_CUPEL = item("spent_cupel");

	public static final BlockEntry<CupelBlock> CUPEL = REGISTRATE.block("cupel", CupelBlock::new)
		.initialProperties(() -> Blocks.TERRACOTTA)
		.properties(p -> p.mapColor(MapColor.QUARTZ).strength(0.6f, 3f).sound(SoundType.CALCITE).noOcclusion())
		.addLayer(() -> RenderType::cutoutMipped)
		.simpleItem()
		.register();

	public static final BlockEntityEntry<CupelBlockEntity> CUPEL_BE = REGISTRATE
		.blockEntity("cupel", CupelBlockEntity::new)
		.validBlocks(CUPEL)
		.renderer(() -> CupelRenderer::new)
		.register();

	// ------------------------------------------------------------------------------------------------ the metals

	/** Bright white, softer than copper: won from lead in a cupel. */
	public static final ItemEntry<Item> SILVER_INGOT = item("silver_ingot");
	public static final ItemEntry<Item> SILVER_NUGGET = item("silver_nugget");
	public static final BlockEntry<Block> SILVER_BLOCK = block("silver_block", MapColor.METAL, 5f);

	/** Bluish silver and so brittle it shatters under a hammer; cast, its face shows a fern of crystals. */
	public static final ItemEntry<Item> ANTIMONY_INGOT = item("antimony_ingot");
	public static final ItemEntry<Item> ANTIMONY_NUGGET = item("antimony_nugget");
	public static final BlockEntry<Block> ANTIMONY_BLOCK = block("antimony_block", MapColor.COLOR_LIGHT_GRAY, 3f);

	/** Pinkish silver, brittle, and heavy as lead; it melts over a campfire. */
	public static final ItemEntry<Item> BISMUTH_INGOT = item("bismuth_ingot");
	public static final ItemEntry<Item> BISMUTH_NUGGET = item("bismuth_nugget");
	public static final BlockEntry<Block> BISMUTH_BLOCK = block("bismuth_block", MapColor.COLOR_PINK, 3f);

	/**
	 * Molten bismuth left to set slowly in a basin: a hopper crystal, its edges grown faster than its faces into
	 * stepped square terraces, under a film of oxide thin enough to show every colour.
	 */
	public static final BlockEntry<BismuthCrystalBlock> BISMUTH_CRYSTAL = REGISTRATE
		.block("bismuth_crystal", BismuthCrystalBlock::new)
		.initialProperties(SharedProperties::softMetal)
		.properties(p -> p.mapColor(MapColor.COLOR_MAGENTA).strength(1.5f, 6f).sound(SoundType.METAL)
			.requiresCorrectToolForDrops().noOcclusion())
		.addLayer(() -> RenderType::cutoutMipped)
		.simpleItem()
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

	public static void register() {
	}
}
