package com.mcremix.registry;

import static com.mcremix.McRemix.REGISTRATE;

import com.mcremix.assembly.BlueprintIcon;
import com.mcremix.blastfurnace.BessemerConverterBlock;
import com.mcremix.blastfurnace.BessemerConverterBlockEntity;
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
 * sections, stacked hearth, bosh, one to four stack rings and top, each built block by block since 0.63.0, of bricks,
 * steel casing, steel pipes and the like since 0.70.0 (stone bricks since 0.78.0); the hot blast stove that heats its
 * blast, built the same way; and the Bessemer converter that blows its pig iron into steel. Models, textures, recipes
 * and text come from tools/gen_blast_furnace.py.
 */
public class ModBlastFurnace {
	/** A stone brick plinth under the steel-jacketed hearth, its taphole and runner in front, its slag notch on its left. */
	public static final BlockEntry<BlastFurnaceSectionBlock> HEARTH = section("blast_furnace_hearth",
		BlastFurnaceSectionBlock::hearth);

	/** The bosh, the bustle pipe round it and the tuyeres blowing into it. */
	public static final BlockEntry<BlastFurnaceSectionBlock> BOSH = section("blast_furnace_bosh",
		BlastFurnaceSectionBlock::bosh);

	/** A ring of the stack, stone brick bound in steel casing; a furnace takes one to four. */
	public static final BlockEntry<BlastFurnaceSectionBlock> STACK = section("blast_furnace_stack",
		BlastFurnaceSectionBlock::stack);

	/** The top: a steel cone up to its charging hopper, and a duct out of the middle of each side a pipe joins. */
	public static final BlockEntry<BlastFurnaceSectionBlock> TOP = section("blast_furnace_top",
		BlastFurnaceSectionBlock::top);

	/** What each section is shown as in JEI, Ponder and the quests (0.70.0): nothing makes them or sets them down. */
	public static final ItemEntry<BlueprintIcon> HEARTH_ITEM = icon(Kind.HEARTH, HEARTH);
	public static final ItemEntry<BlueprintIcon> BOSH_ITEM = icon(Kind.BOSH, BOSH);
	public static final ItemEntry<BlueprintIcon> STACK_ITEM = icon(Kind.STACK, STACK);
	public static final ItemEntry<BlueprintIcon> TOP_ITEM = icon(Kind.TOP, TOP);

	public static final BlockEntityEntry<BlastFurnaceBlockEntity> FURNACE_BE = REGISTRATE
		.blockEntity("blast_furnace", BlastFurnaceBlockEntity::new)
		.validBlocks(HEARTH, BOSH, STACK, TOP)
		.renderer(() -> BlastFurnaceRenderer::new)
		.register();

	/** A hot blast stove, built of stone bricks, steel casing and a steel pipe: a steel shell full of checker bricks. */
	public static final BlockEntry<HotBlastStoveBlock> STOVE = REGISTRATE.block("hot_blast_stove", HotBlastStoveBlock::new)
		.initialProperties(() -> Blocks.IRON_BLOCK)
		.properties(ModBlastFurnace::sturdy)
		.properties(p -> p.lightLevel(HotBlastStoveBlock::light))
		.addLayer(() -> RenderType::cutoutMipped)
		.register();

	/** What the stove is shown as in JEI, Ponder and the quests (0.70.0). */
	public static final ItemEntry<BlueprintIcon> STOVE_ITEM = ModAssembly.icon("hot_blast_stove",
		() -> HotBlastStove.BLUEPRINT, STOVE);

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
	 * A section, formed from what it is built of: it lets light through, never smothers anyone, no piston moves part of
	 * it, and it breaks with a pickaxe. It has no item of its own.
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

	private static ItemEntry<BlueprintIcon> icon(Kind kind, BlockEntry<BlastFurnaceSectionBlock> section) {
		return ModAssembly.icon(kind.id(), () -> BlastFurnaceSection.blueprint(kind), section);
	}

	/** What a section is shown as. */
	public static ItemEntry<BlueprintIcon> icon(Kind kind) {
		return switch (kind) {
			case HEARTH -> HEARTH_ITEM;
			case BOSH -> BOSH_ITEM;
			case STACK -> STACK_ITEM;
			case TOP -> TOP_ITEM;
		};
	}

	static BlockBehaviour.Properties sturdy(BlockBehaviour.Properties p) {
		return p.mapColor(MapColor.COLOR_GRAY).sound(SoundType.NETHERITE_BLOCK).strength(5f, 6f).noOcclusion()
			.requiresCorrectToolForDrops().pushReaction(PushReaction.BLOCK).isSuffocating((s, l, pos) -> false)
			.isViewBlocking((s, l, pos) -> false);
	}

	public static void register() {}
}
