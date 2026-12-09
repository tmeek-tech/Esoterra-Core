package com.mcremix.registry;

import static com.mcremix.McRemix.REGISTRATE;

import com.mcremix.assembly.BlueprintIcon;
import com.mcremix.client.BeehiveOvenRenderer;
import com.mcremix.oven.BeehiveOven;
import com.mcremix.oven.BeehiveOvenBlock;
import com.mcremix.oven.BeehiveOvenBlockEntity;
import com.simibubi.create.api.boiler.BoilerHeater;
import com.tterrag.registrate.util.entry.BlockEntityEntry;
import com.tterrag.registrate.util.entry.BlockEntry;
import com.tterrag.registrate.util.entry.ItemEntry;

import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

/**
 * The beehive oven (0.112.0, Taran: "Can you add a beehive oven for smelting anything above hot?" and "Can you also make
 * it a multiblock?"): thirty-two Fire Bricks laid round a hollow chamber, formed into one oven that fires above Hot,
 * heats what stands on its chimney mouth and cokes coal on its own gas ({@link BeehiveOvenBlockEntity}). Its blocks
 * break as fire bricks do; it has no item of its own, only one it is shown as. Models, textures and text come from
 * tools/gen_oven.py.
 * <p>
 * And what it is built of (0.113.0, Taran's card: "Fire bricks, a new block"): Fire Clay, a bed of it a block thick under
 * every coal seam (com.mcremix.ores.Body), breaks into balls of it as clay does, which fire at Hot into Fire Bricks,
 * four to a block, with stairs, slabs and walls as vanilla's bricks have. Until 0.112.0 the oven was vanilla's Bricks.
 */
public class ModOven {
	/** Underclay: the soil the coal swamps grew in, a block thick under every coal seam. */
	public static final BlockEntry<Block> FIRE_CLAY = REGISTRATE.block("fire_clay", Block::new)
		.initialProperties(() -> Blocks.CLAY)
		.properties(p -> p.mapColor(MapColor.CLAY))
		.simpleItem()
		.register();

	public static final ItemEntry<Item> FIRE_CLAY_BALL = REGISTRATE.item("fire_clay_ball", Item::new)
		.register();

	/** A fire clay ball fired at Hot: a brick that takes the heat that would crack the Furnace's stone. */
	public static final ItemEntry<Item> FIRE_BRICK = REGISTRATE.item("fire_brick", Item::new)
		.register();

	public static final BlockEntry<Block> FIRE_BRICKS = REGISTRATE.block("fire_bricks", Block::new)
		.initialProperties(() -> Blocks.BRICKS)
		.properties(p -> p.mapColor(MapColor.RAW_IRON))
		.simpleItem()
		.register();

	public static final BlockEntry<StairBlock> FIRE_BRICK_STAIRS = REGISTRATE
		.block("fire_brick_stairs", p -> new StairBlock(() -> ModOven.FIRE_BRICKS.getDefaultState(), p))
		.initialProperties(() -> Blocks.BRICK_STAIRS)
		.properties(p -> p.mapColor(MapColor.RAW_IRON))
		.simpleItem()
		.register();

	public static final BlockEntry<SlabBlock> FIRE_BRICK_SLAB = REGISTRATE.block("fire_brick_slab", SlabBlock::new)
		.initialProperties(() -> Blocks.BRICK_SLAB)
		.properties(p -> p.mapColor(MapColor.RAW_IRON))
		.simpleItem()
		.register();

	public static final BlockEntry<WallBlock> FIRE_BRICK_WALL = REGISTRATE.block("fire_brick_wall", WallBlock::new)
		.initialProperties(() -> Blocks.BRICK_WALL)
		.properties(p -> p.mapColor(MapColor.RAW_IRON))
		.simpleItem()
		.register();

	public static final BlockEntry<BeehiveOvenBlock> OVEN = REGISTRATE.block("beehive_oven", BeehiveOvenBlock::new)
		.initialProperties(() -> Blocks.BRICKS)
		.properties(p -> p.mapColor(MapColor.RAW_IRON).sound(SoundType.STONE).strength(2f, 6f).noOcclusion()
			.requiresCorrectToolForDrops().pushReaction(PushReaction.BLOCK).isSuffocating((s, l, pos) -> false)
			.isViewBlocking((s, l, pos) -> false).lightLevel(BeehiveOvenBlock::light))
		.addLayer(() -> RenderType::cutoutMipped)
		.onRegister(block -> BoilerHeater.REGISTRY.register(block, BeehiveOvenBlock::boilerHeat))
		.register();

	/** What the oven is shown as in JEI, Ponder and the quests. */
	public static final ItemEntry<BlueprintIcon> OVEN_ITEM = ModAssembly.icon("beehive_oven", () -> BeehiveOven.BLUEPRINT,
		OVEN);

	public static final BlockEntityEntry<BeehiveOvenBlockEntity> OVEN_BE = REGISTRATE
		.blockEntity("beehive_oven", BeehiveOvenBlockEntity::new)
		.validBlocks(OVEN)
		.renderer(() -> BeehiveOvenRenderer::new)
		.register();

	public static void register() {}
}
