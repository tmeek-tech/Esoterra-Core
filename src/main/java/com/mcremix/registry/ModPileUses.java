package com.mcremix.registry;

import static com.mcremix.McRemix.REGISTRATE;

import com.mcremix.polonium.PoloniumHeaterBlock;
import com.mcremix.polonium.PoloniumHeaterBlockEntity;
import com.mcremix.polonium.PoloniumHeaterItem;
import com.simibubi.create.api.boiler.BoilerHeater;
import com.tterrag.registrate.util.entry.BlockEntityEntry;
import com.tterrag.registrate.util.entry.BlockEntry;

import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.material.MapColor;

/**
 * The graphite pile's uses (0.133.0, card 117's pick): the polonium heater (cards 125 to 127), polonium beads set into
 * a steel drum to heat whatever stands on it, Searing while it holds over two beads' worth, falling as its polonium
 * halves every 138 days into lead. The Radioisotope Generator, its plutonium-238 and its lead telluride couples (cards
 * 118 to 124) were taken out in 0.139.0, as Taran asked. Models, textures, recipes, tags and text come from
 * tools/gen_pile_uses.py and tools/art_pile_uses.py.
 */
public class ModPileUses {
	// ------------------------------------------------------------------------------------------------ the heater

	public static final BlockEntry<PoloniumHeaterBlock> POLONIUM_HEATER = REGISTRATE
		.block("polonium_heater", PoloniumHeaterBlock::new)
		.initialProperties(() -> Blocks.IRON_BLOCK)
		.properties(p -> p.mapColor(MapColor.METAL).sound(SoundType.METAL).requiresCorrectToolForDrops()
			.strength(3f, 6f).lightLevel(PoloniumHeaterBlock::lightLevel))
		.addLayer(() -> RenderType::cutout)
		.onRegister(block -> BoilerHeater.REGISTRY.register(block, PoloniumHeaterBlock::boilerHeat))
		.item(PoloniumHeaterItem::new)
		.build()
		.register();

	public static final BlockEntityEntry<PoloniumHeaterBlockEntity> POLONIUM_HEATER_BE = REGISTRATE
		.blockEntity("polonium_heater", PoloniumHeaterBlockEntity::new)
		.validBlocks(POLONIUM_HEATER)
		.register();

	/** Loads the class, so that its entries are registered in this order. */
	public static void register() {
	}
}
