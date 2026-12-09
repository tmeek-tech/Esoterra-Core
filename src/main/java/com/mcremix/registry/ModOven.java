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
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

/**
 * The beehive oven (0.112.0, Taran: "Can you add a beehive oven for smelting anything above hot?" and "Can you also make
 * it a multiblock?"): thirty-two Bricks laid round a hollow chamber, formed into one oven that fires above Hot, heats
 * what stands on its chimney mouth and cokes coal on its own gas ({@link BeehiveOvenBlockEntity}). Its blocks break as
 * bricks do; it has no item of its own, only one it is shown as. Models, textures and text come from tools/gen_oven.py.
 */
public class ModOven {
	public static final BlockEntry<BeehiveOvenBlock> OVEN = REGISTRATE.block("beehive_oven", BeehiveOvenBlock::new)
		.initialProperties(() -> Blocks.BRICKS)
		.properties(p -> p.mapColor(MapColor.COLOR_RED).sound(SoundType.STONE).strength(2f, 6f).noOcclusion()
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
