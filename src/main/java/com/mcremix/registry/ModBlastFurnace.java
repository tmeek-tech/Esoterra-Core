package com.mcremix.registry;

import static com.mcremix.McRemix.REGISTRATE;

import com.mcremix.blastfurnace.BessemerConverterBlock;
import com.mcremix.blastfurnace.BessemerConverterBlockEntity;
import com.mcremix.assembly.SectionCoreBlock;
import com.mcremix.assembly.SectionCoreItem;
import com.mcremix.blastfurnace.BlastFurnaceBlockEntity;
import com.mcremix.blastfurnace.BlastFurnaceSection;
import com.mcremix.blastfurnace.BlastFurnaceSection.Kind;
import com.mcremix.blastfurnace.HotBlastStove;
import com.mcremix.blastfurnace.BlastFurnaceSectionBlock;
import com.mcremix.blastfurnace.HotBlastStoveBlock;
import com.mcremix.blastfurnace.HotBlastStoveBlockEntity;
import com.mcremix.client.BessemerConverterRenderer;
import com.mcremix.client.BlastFurnaceRenderer;
import com.simibubi.create.api.stress.BlockStressValues;
import com.tterrag.registrate.util.entry.BlockEntityEntry;
import com.tterrag.registrate.util.entry.BlockEntry;
import com.tterrag.registrate.util.entry.ItemEntry;
import com.tterrag.registrate.util.nullness.NonNullFunction;

import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

/**
 * The blast furnace (0.53.0, Taran's yes of 2026-11-30 to "a blast furnace multiblock for making steel"): its four
 * sections, stacked hearth, bosh, one to four stack rings and top, each built block by block round its item since
 * 0.63.0; the hot blast stove that heats its blast, built the same way; and the Bessemer converter that blows its pig
 * iron into steel. Models, textures, recipes and text come from tools/gen_blast_furnace.py (the cores' from
 * tools/gen_assembly.py).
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

	/** Each section's core, set down by the section's item before the rest is built round it (0.63.0). */
	public static final BlockEntry<SectionCoreBlock> HEARTH_CORE = core(Kind.HEARTH, HEARTH);
	public static final ItemEntry<SectionCoreItem> HEARTH_ITEM = Cores.item(Kind.HEARTH.id(), HEARTH_CORE, HEARTH);
	public static final BlockEntry<SectionCoreBlock> BOSH_CORE = core(Kind.BOSH, BOSH);
	public static final ItemEntry<SectionCoreItem> BOSH_ITEM = Cores.item(Kind.BOSH.id(), BOSH_CORE, BOSH);
	public static final BlockEntry<SectionCoreBlock> STACK_CORE = core(Kind.STACK, STACK);
	public static final ItemEntry<SectionCoreItem> STACK_ITEM = Cores.item(Kind.STACK.id(), STACK_CORE, STACK);
	public static final BlockEntry<SectionCoreBlock> TOP_CORE = core(Kind.TOP, TOP);
	public static final ItemEntry<SectionCoreItem> TOP_ITEM = Cores.item(Kind.TOP.id(), TOP_CORE, TOP);

	public static final BlockEntityEntry<BlastFurnaceBlockEntity> FURNACE_BE = REGISTRATE
		.blockEntity("blast_furnace", BlastFurnaceBlockEntity::new)
		.validBlocks(HEARTH, BOSH, STACK, TOP)
		.renderer(() -> BlastFurnaceRenderer::new)
		.register();

	/** A hot blast stove, built round its item: a steel shell full of checker bricks on a brick plinth. */
	public static final BlockEntry<HotBlastStoveBlock> STOVE = REGISTRATE.block("hot_blast_stove", HotBlastStoveBlock::new)
		.initialProperties(() -> Blocks.IRON_BLOCK)
		.properties(ModBlastFurnace::sturdy)
		.properties(p -> p.lightLevel(HotBlastStoveBlock::light))
		.addLayer(() -> RenderType::cutoutMipped)
		.register();

	/** The stove's core, its burner, set down by the stove's item before the rest is built round it (0.63.0). */
	public static final BlockEntry<SectionCoreBlock> STOVE_CORE = Cores.core("hot_blast_stove",
		() -> HotBlastStove.BLUEPRINT, STOVE, MapColor.COLOR_GRAY, SoundType.NETHERITE_BLOCK);
	public static final ItemEntry<SectionCoreItem> STOVE_ITEM = Cores.item("hot_blast_stove", STOVE_CORE, STOVE);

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
	 * A section, built round its item: it lets light through, never smothers anyone, no piston moves part of it, and it
	 * breaks with a pickaxe. It has no item of its own; its core's item is the section's.
	 */
	private static BlockEntry<BlastFurnaceSectionBlock> section(String name,
		NonNullFunction<BlockBehaviour.Properties, BlastFurnaceSectionBlock> factory) {
		return REGISTRATE.block(name, factory)
			.initialProperties(() -> Blocks.IRON_BLOCK)
			.properties(ModBlastFurnace::sturdy)
			.properties(p -> p.lightLevel(BlastFurnaceSectionBlock::light))
			.addLayer(() -> RenderType::cutoutMipped)
			.register();
	}

	private static BlockEntry<SectionCoreBlock> core(Kind kind, BlockEntry<BlastFurnaceSectionBlock> section) {
		return Cores.core(kind.id(), () -> BlastFurnaceSection.blueprint(kind), section, MapColor.COLOR_GRAY,
			SoundType.NETHERITE_BLOCK);
	}

	/** A section's core. */
	public static BlockEntry<SectionCoreBlock> core(Kind kind) {
		return switch (kind) {
			case HEARTH -> HEARTH_CORE;
			case BOSH -> BOSH_CORE;
			case STACK -> STACK_CORE;
			case TOP -> TOP_CORE;
		};
	}

	static BlockBehaviour.Properties sturdy(BlockBehaviour.Properties p) {
		return p.mapColor(MapColor.COLOR_GRAY).sound(SoundType.NETHERITE_BLOCK).strength(5f, 6f).noOcclusion()
			.requiresCorrectToolForDrops().pushReaction(PushReaction.BLOCK).isSuffocating((s, l, pos) -> false)
			.isViewBlocking((s, l, pos) -> false);
	}

	public static void register() {}
}
