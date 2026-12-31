package com.mcremix.registry;

import static com.mcremix.McRemix.REGISTRATE;

import com.mcremix.McRemix;
import com.mcremix.pockets.PocketKind;
import com.mcremix.thermite.ThermiteCrucibleBlock;
import com.mcremix.thermite.ThermiteCrucibleBlockEntity;
import com.tterrag.registrate.util.entry.BlockEntityEntry;
import com.tterrag.registrate.util.entry.BlockEntry;
import com.tterrag.registrate.util.entry.ItemEntry;

import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Refinery leftovers (0.124.0), the fourth stage of the goal of collecting every element (design/periodic-table.md,
 * stage 4): vanadium, gallium, germanium, selenium, cadmium, indium, tellurium and thallium, eight elements nobody
 * mines for, which turn up in what the big works throw away.
 * <ul>
 * <li><b>Vanadium</b> comes out of the Bessemer converter's slag, a little for every pig iron it blows: roasted with
 * soda ash, leached, brought down by ammonium chloride and fired into vanadium oxide, which thermite frees in a
 * {@link ThermiteCrucibleBlock Thermite Crucible}.</li>
 * <li><b>Gallium</b> comes out of the Bayer process's spent liquor, drawn out by an Electrolyser.</li>
 * <li><b>Cadmium</b>, <b>germanium</b> and <b>indium</b> come out of zinc won wet: zinc dust brings down cadmium, and
 * the leach residue gives germanium chloride to a still and indium to aluminium.</li>
 * <li><b>Selenium</b> and <b>thallium</b> come out of the sludge sulfuric acid vats settle out: fired, it gives off
 * selenium dioxide, which sulfur dioxide brings down red, and leaves the thallium behind.</li>
 * <li><b>Tellurium</b> comes out of calaverite, a gold telluride out of crystal pockets, fused with soda ash.</li>
 * </ul>
 * Models, textures, recipes, tags and text come from tools/gen_refinery.py and tools/art_refinery.py.
 */
public class ModRefinery {
	// ------------------------------------------------------------------------------------------------ vanadium

	/** What a Bessemer converter tips out after its steel, one for every 9 ingots of pig iron blown: black and glassy. */
	public static final ItemEntry<Item> VANADIUM_SLAG = item("vanadium_slag");
	/** Vanadium slag roasted with soda ash in a heated basin: its vanadium now dissolves in water. */
	public static final ItemEntry<Item> ROASTED_VANADIUM_SLAG = item("roasted_vanadium_slag");
	/** Sal ammoniac: the white smoke where ammonia meets hydrogen chloride, settled into crystals. */
	public static final ItemEntry<Item> AMMONIUM_CHLORIDE = item("ammonium_chloride");
	/** What ammonium chloride brings down out of vanadate liquor: a pale yellow powder. */
	public static final ItemEntry<Item> AMMONIUM_VANADATE = item("ammonium_vanadate");
	/** Vanadium pentoxide, orange-brown: ammonium vanadate fired Hot, its ammonia given back. */
	public static final ItemEntry<Item> VANADIUM_OXIDE = item("vanadium_oxide");
	/** An aluminium ingot milled to a fine grey powder: it takes the oxygen from a metal's oxide, given the heat. */
	public static final ItemEntry<Item> ALUMINIUM_POWDER = item("aluminium_powder");
	/** Vanadium oxide stirred with aluminium powder: a charge for a Thermite Crucible. */
	public static final ItemEntry<Item> VANADIUM_THERMITE = item("vanadium_thermite");
	/** What a charge of vanadium thermite leaves at the bottom of the crucible: a rounded button of grey metal. */
	public static final ItemEntry<Item> VANADIUM_BUTTON = item("vanadium_button");
	/** Magnesium coiled thin: lit, it burns hot enough to light thermite, which nothing cooler will. */
	public static final ItemEntry<Item> MAGNESIUM_RIBBON = item("magnesium_ribbon");

	public static final BlockEntry<ThermiteCrucibleBlock> THERMITE_CRUCIBLE = REGISTRATE
		.block("thermite_crucible", ThermiteCrucibleBlock::new)
		.initialProperties(() -> Blocks.BRICKS)
		.properties(p -> p.mapColor(MapColor.RAW_IRON).strength(2f, 6f).requiresCorrectToolForDrops().noOcclusion()
			.lightLevel(ThermiteCrucibleBlock::light))
		.simpleItem()
		.register();

	public static final BlockEntityEntry<ThermiteCrucibleBlockEntity> THERMITE_CRUCIBLE_BE = REGISTRATE
		.blockEntity("thermite_crucible", ThermiteCrucibleBlockEntity::new)
		.validBlocks(THERMITE_CRUCIBLE)
		.register();

	// ------------------------------------------------------------------------------------------------ zinc won wet

	/** Zinc milled to a dark grey powder: stirred through zinc liquor, it brings down the metals nobler than zinc. */
	public static final ItemEntry<Item> ZINC_DUST = item("zinc_dust");
	/** What sulfuric acid leaves of zinc calcine now and then: a brown mud holding germanium and indium. */
	public static final ItemEntry<Item> ZINC_LEACH_RESIDUE = item("zinc_leach_residue");
	/** Cadmium as zinc dust brings it down: grey and spongy, full of liquor. Melted, it gives a third of an ingot. */
	public static final ItemEntry<Item> CADMIUM_SPONGE = item("cadmium_sponge");
	/** Germanium chloride stirred into water: a white powder that charcoal reduces in a heated basin. */
	public static final ItemEntry<Item> GERMANIUM_OXIDE = item("germanium_oxide");
	/** Germanium: grey and lustrous, hard and brittle as glass, which it nearly is. */
	public static final ItemEntry<Item> GERMANIUM = item("germanium");
	/** Indium as aluminium brings it down out of indium liquor: soft and spongy. */
	public static final ItemEntry<Item> INDIUM_SPONGE = item("indium_sponge");

	// ------------------------------------------------------------------------------------------------ acid sludge

	/** What a sulfuric acid vat settles out now and then: a red-brown mud holding selenium and thallium. */
	public static final ItemEntry<Item> ACID_SLUDGE = item("acid_sludge");
	/** Acid sludge fired Hot, its selenium gone off as selenium dioxide. */
	public static final ItemEntry<Item> ROASTED_ACID_SLUDGE = item("roasted_acid_sludge");
	/** Selenium as sulfur dioxide brings it down out of water: a brick-red powder. Warmed, it turns grey. */
	public static final ItemEntry<Item> RED_SELENIUM = item("red_selenium");
	/** Red selenium warmed: grey crystals with a metal's shine, which conduct better in the light than the dark. */
	public static final ItemEntry<Item> GREY_SELENIUM = item("grey_selenium");
	/** Thallium as zinc dust brings it down out of the sludge's calcine: grey and spongy. */
	public static final ItemEntry<Item> THALLIUM_SPONGE = item("thallium_sponge");

	// ------------------------------------------------------------------------------------------------ tellurium

	/** Gold telluride, brassy blades out of crystal pockets in tuff: the only common mineral of gold that isn't gold itself. */
	public static final ItemEntry<Item> CALAVERITE = ModPockets.mineral(PocketKind.CALAVERITE);
	/** Calaverite fused with soda ash and charcoal: a dark frit whose tellurium water leaches, leaving its gold. */
	public static final ItemEntry<Item> TELLURIDE_FRIT = item("telluride_frit");
	/** Tellurium: silver-white and brittle, a metal that shatters like a crystal. */
	public static final ItemEntry<Item> TELLURIUM = item("tellurium");

	// ------------------------------------------------------------------------------------------------ the metals

	/** Bluish silver, and it melts in your hand, at 30 C; liquid, it creeps into aluminium and crumbles it. */
	public static final ItemEntry<Item> GALLIUM_INGOT = item("gallium_ingot");
	public static final ItemEntry<Item> GALLIUM_NUGGET = item("gallium_nugget");
	public static final BlockEntry<Block> GALLIUM_BLOCK = block("gallium_block", MapColor.METAL, 1f);

	/** Soft and silver with a bluish cast; poisonous. */
	public static final ItemEntry<Item> CADMIUM_INGOT = item("cadmium_ingot");
	public static final ItemEntry<Item> CADMIUM_NUGGET = item("cadmium_nugget");
	public static final BlockEntry<Block> CADMIUM_BLOCK = block("cadmium_block", MapColor.COLOR_LIGHT_GRAY, 2f);

	/** So soft a fingernail marks it, and it cries when bent, as tin does. */
	public static final ItemEntry<Item> INDIUM_INGOT = item("indium_ingot");
	public static final ItemEntry<Item> INDIUM_NUGGET = item("indium_nugget");
	public static final BlockEntry<Block> INDIUM_BLOCK = block("indium_block", MapColor.QUARTZ, 1f);

	/** Soft and grey, tarnishing in hours; poisonous, as its salts are. */
	public static final ItemEntry<Item> THALLIUM_INGOT = item("thallium_ingot");
	public static final ItemEntry<Item> THALLIUM_NUGGET = item("thallium_nugget");
	public static final BlockEntry<Block> THALLIUM_BLOCK = block("thallium_block", MapColor.COLOR_GRAY, 1.5f);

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

	// ------------------------------------------------------------------------------------------------ particles

	private static final DeferredRegister<ParticleType<?>> PARTICLE_TYPES =
		DeferredRegister.create(ForgeRegistries.PARTICLE_TYPES, McRemix.ID);
	/**
	 * A drop of molten metal spat out of burning thermite (0.125.0): the game's lava drop, without the soot a lava drop
	 * trails, which showed burning thermite flecked with black specks (MeltDropParticle).
	 */
	public static final RegistryObject<SimpleParticleType> MELT_DROP =
		PARTICLE_TYPES.register("melt_drop", () -> new SimpleParticleType(false));
	/**
	 * A mote of a running graphite pile's blue glow, drifting out of a line's open end (0.139.0, FuelChannelBlock's
	 * motes; PileGlowParticle). The mod's particles are all registered here.
	 */
	public static final RegistryObject<SimpleParticleType> PILE_GLOW =
		PARTICLE_TYPES.register("pile_glow", () -> new SimpleParticleType(false));

	public static void register(IEventBus modBus) {
		PARTICLE_TYPES.register(modBus);
	}
}
