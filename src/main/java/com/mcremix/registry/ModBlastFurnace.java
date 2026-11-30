package com.mcremix.registry;

import static com.mcremix.McRemix.REGISTRATE;

import com.mcremix.blastfurnace.BessemerConverterBlock;
import com.mcremix.blastfurnace.BessemerConverterBlockEntity;
import com.mcremix.blastfurnace.BlastFurnaceBlockEntity;
import com.mcremix.blastfurnace.BlastFurnaceSectionBlock;
import com.mcremix.blastfurnace.BlastFurnaceSectionItem;
import com.mcremix.blastfurnace.HotBlastStoveBlock;
import com.mcremix.blastfurnace.HotBlastStoveBlockEntity;
import com.mcremix.blastfurnace.HotBlastStoveItem;
import com.mcremix.client.BessemerConverterRenderer;
import com.mcremix.client.BlastFurnaceRenderer;
import com.simibubi.create.api.stress.BlockStressValues;
import com.tterrag.registrate.util.entry.BlockEntityEntry;
import com.tterrag.registrate.util.entry.BlockEntry;
import com.tterrag.registrate.util.nullness.NonNullFunction;

import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

/**
 * The blast furnace (0.53.0, Taran's yes of 2026-11-30 to "a blast furnace multiblock for making steel"): its four
 * sections, each set down whole by its item and stacked hearth, bosh, one to four stack rings and top; the hot blast
 * stove that heats its blast; and the Bessemer converter that blows its pig iron into steel. Models, textures, recipes
 * and text come from tools/gen_blast_furnace.py.
 */
public class ModBlastFurnace {
	/** A brick plinth and the steel-jacketed hearth, the taphole and its runner in front and the slag notch on its left. */
	public static final BlockEntry<BlastFurnaceSectionBlock> HEARTH = section("blast_furnace_hearth",
		BlastFurnaceSectionBlock::hearth);

	/** The bosh, the bustle pipe round it and the tuyeres blowing into it. */
	public static final BlockEntry<BlastFurnaceSectionBlock> BOSH = section("blast_furnace_bosh",
		BlastFurnaceSectionBlock::bosh);

	/** A ring of the stack, fire brick in steel bands; a furnace takes one to four. */
	public static final BlockEntry<BlastFurnaceSectionBlock> STACK = section("blast_furnace_stack",
		BlastFurnaceSectionBlock::stack);

	/** The top: the throat under its charging bell and the four uptakes round it with their bleeders. */
	public static final BlockEntry<BlastFurnaceSectionBlock> TOP = section("blast_furnace_top",
		BlastFurnaceSectionBlock::top);

	public static final BlockEntityEntry<BlastFurnaceBlockEntity> FURNACE_BE = REGISTRATE
		.blockEntity("blast_furnace", BlastFurnaceBlockEntity::new)
		.validBlocks(HEARTH, BOSH, STACK, TOP)
		.renderer(() -> BlastFurnaceRenderer::new)
		.register();

	/** A hot blast stove, set down whole by its item: a steel shell full of checker bricks on a brick plinth. */
	public static final BlockEntry<HotBlastStoveBlock> STOVE = REGISTRATE.block("hot_blast_stove", HotBlastStoveBlock::new)
		.initialProperties(() -> Blocks.IRON_BLOCK)
		.properties(ModBlastFurnace::sturdy)
		.properties(p -> p.lightLevel(HotBlastStoveBlock::light))
		.addLayer(() -> RenderType::cutoutMipped)
		.item(HotBlastStoveItem::new)
		.build()
		.register();

	public static final BlockEntityEntry<HotBlastStoveBlockEntity> STOVE_BE = REGISTRATE
		.blockEntity("hot_blast_stove", HotBlastStoveBlockEntity::new)
		.validBlocks(STOVE)
		.register();

	/**
	 * The Bessemer converter, its vessel hung on a shaft as a crucible is; a heavier load on it than a crucible's, for the
	 * steel vessel and the metal in it.
	 */
	public static final BlockEntry<BessemerConverterBlock> CONVERTER = REGISTRATE
		.block("bessemer_converter", BessemerConverterBlock::new)
		.initialProperties(() -> Blocks.IRON_BLOCK)
		.properties(p -> p.mapColor(MapColor.COLOR_GRAY).sound(SoundType.NETHERITE_BLOCK).strength(5f, 6f).noOcclusion()
			.requiresCorrectToolForDrops())
		.addLayer(() -> RenderType::cutoutMipped)
		.onRegister(block -> BlockStressValues.IMPACTS.register(block, () -> 4.0))
		.simpleItem()
		.register();

	public static final BlockEntityEntry<BessemerConverterBlockEntity> CONVERTER_BE = REGISTRATE
		.blockEntity("bessemer_converter", BessemerConverterBlockEntity::new)
		.validBlocks(CONVERTER)
		.renderer(() -> BessemerConverterRenderer::new)
		.register();

	/**
	 * A section, set down whole by its item: it lets light through, never smothers anyone, no piston moves part of it,
	 * and it breaks with a pickaxe.
	 */
	private static BlockEntry<BlastFurnaceSectionBlock> section(String name,
		NonNullFunction<BlockBehaviour.Properties, BlastFurnaceSectionBlock> factory) {
		return REGISTRATE.block(name, factory)
			.initialProperties(() -> Blocks.IRON_BLOCK)
			.properties(ModBlastFurnace::sturdy)
			.properties(p -> p.lightLevel(BlastFurnaceSectionBlock::light))
			.addLayer(() -> RenderType::cutoutMipped)
			.item(BlastFurnaceSectionItem::new)
			.build()
			.register();
	}

	static BlockBehaviour.Properties sturdy(BlockBehaviour.Properties p) {
		return p.mapColor(MapColor.COLOR_GRAY).sound(SoundType.NETHERITE_BLOCK).strength(5f, 6f).noOcclusion()
			.requiresCorrectToolForDrops().pushReaction(PushReaction.BLOCK).isSuffocating((s, l, pos) -> false)
			.isViewBlocking((s, l, pos) -> false);
	}

	public static void register() {}
}
