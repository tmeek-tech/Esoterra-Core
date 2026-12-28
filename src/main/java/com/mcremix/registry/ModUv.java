package com.mcremix.registry;

import static com.mcremix.McRemix.REGISTRATE;

import com.mcremix.client.uv.UvLampRenderer;
import com.mcremix.uv.MineralCrustBlock;
import com.mcremix.uv.UvLampBlock;
import com.mcremix.uv.UvLampBlockEntity;
import com.mcremix.uv.UvLampItem;
import com.mcremix.uv.UvLight;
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
 * The UV Lamp and the minerals it finds (0.158.0; Taran, 2026-12-28: "it would be fun to add a UV light to the game if any
 * of the minerals fluoresce").
 * <ul>
 * <li><b>The UV Lamp</b> ({@link UvLampBlock}, {@link UvLampItem}): mercury vapour in a tube of fused quartz, held or set
 * down. {@link UvLight} says how its light travels.</li>
 * <li><b>Scheelite</b> and <b>powellite</b>, tungsten's and molybdenum's calcium salts, whose ore blocks look like plain
 * rock until the lamp shines on them ({@link com.mcremix.ores.HiddenOreBlock}): blue-white and yellow.</li>
 * <li><b>Willemite</b>, zinc's silicate, green beside red-glowing calcite in marble, as at Franklin, New Jersey.</li>
 * <li><b>Autunite</b>, uranium's phosphate, bright green, in a thin crust on the walls of caves near uranium veins
 * ({@link MineralCrustBlock}, {@link com.mcremix.ores.AutuniteCrusts}).</li>
 * </ul>
 * Zircon, spodumene and diamonds the mod already had glow too. Which pixels of a texture glow, and in what colour, is a
 * picture of its own beside it (tools/gen_uv.py, client/uv/UvGlow). Models, textures, recipes, tags and text come from
 * tools/gen_uv.py and tools/art_uv.py, the ore blocks' from tools/gen_ores.py.
 */
public class ModUv {
	/** Quartz melted in the Arc Furnace and drawn into a tube: clear to ultraviolet, as window glass is not. */
	public static final ItemEntry<Item> QUARTZ_TUBE = item("quartz_tube");
	/** A quartz tube with an electrode in each end, a drop of mercury and a little argon to start it. */
	public static final ItemEntry<Item> MERCURY_VAPOUR_TUBE = item("mercury_vapour_tube");

	/** Calcium tungstate: white, heavy, and easily taken for quartz until it glows blue-white. */
	public static final ItemEntry<Item> SCHEELITE = item("scheelite");
	/** Calcium molybdate: straw yellow, and yellow under the lamp. */
	public static final ItemEntry<Item> POWELLITE = item("powellite");
	/** Zinc silicate: honey and pale green, and the brightest green under the lamp. */
	public static final ItemEntry<Item> WILLEMITE = item("willemite");
	/** Calcium uranyl phosphate, in square yellow-green scales. */
	public static final ItemEntry<Item> AUTUNITE = item("autunite");

	public static final BlockEntry<MineralCrustBlock> AUTUNITE_CRUST = REGISTRATE
		.block("autunite_crust", MineralCrustBlock::new)
		.properties(p -> p.mapColor(MapColor.COLOR_LIGHT_GREEN).sound(SoundType.CALCITE).strength(0.3f)
			.noCollission().pushReaction(PushReaction.DESTROY))
		.addLayer(() -> RenderType::cutout)
		.simpleItem()
		.register();

	public static final BlockEntry<UvLampBlock> UV_LAMP = REGISTRATE
		.block("uv_lamp", UvLampBlock::new)
		.initialProperties(() -> Blocks.IRON_BLOCK)
		.properties(p -> p.mapColor(MapColor.METAL).sound(SoundType.LANTERN).strength(1.5f).noOcclusion()
			.lightLevel(state -> state.getValue(UvLampBlock.LIT) ? UvLight.BLOCK_LIGHT : 0))
		.addLayer(() -> RenderType::cutout)
		.item(UvLampItem::new)
		.properties(p -> p.stacksTo(1))
		.build()
		.register();

	public static final BlockEntityEntry<UvLampBlockEntity> UV_LAMP_BE = REGISTRATE
		.<UvLampBlockEntity>blockEntity("uv_lamp", UvLampBlockEntity::new)
		.renderer(() -> UvLampRenderer::new)
		.validBlocks(UV_LAMP)
		.register();

	private static ItemEntry<Item> item(String id) {
		return REGISTRATE.item(id, Item::new).register();
	}

	/** Loads the class, so that its entries are registered in this order. */
	public static void register() {
	}
}
