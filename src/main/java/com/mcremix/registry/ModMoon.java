package com.mcremix.registry;

import static com.mcremix.McRemix.REGISTRATE;

import java.util.function.Supplier;

import com.mcremix.McRemix;
import com.mcremix.fusion.FusionHeaterBlock;
import com.mcremix.fusion.FusionHeaterBlockEntity;
import com.mcremix.moon.IronMeteoriteBlock;
import com.mcremix.moon.MeteoriticIronBlock;
import com.mcremix.moon.MoonBiomeSource;
import com.mcremix.moon.MoonChunkGenerator;
import com.mcremix.moon.RegolithBlock;
import com.mcremix.ores.Host;
import com.mcremix.ores.Mineral;
import com.mojang.serialization.Codec;
import com.simibubi.create.api.boiler.BoilerHeater;
import com.tterrag.registrate.util.entry.BlockEntityEntry;
import com.tterrag.registrate.util.entry.BlockEntry;
import com.tterrag.registrate.util.entry.ItemEntry;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

/**
 * The moon (0.46.0, the rocket-and-moon design): its terrain generator and biome source, and its rock: regolith, the
 * dark regolith of the plains, and anorthosite, the bright rock of the highlands, with cobbled, polished and brick
 * forms to build with. Its dimension, biomes and damage are data; models, textures, recipes and text come from
 * tools/gen_rocket.py. Since 0.54.0, the fusion heater that burns the helium-3 roasted out of its dust. Since 0.160.0,
 * the iron meteorites lying in its craters, with osmium and iridium in them (tools/gen_meteorites.py).
 */
public class ModMoon {
	private static final DeferredRegister<Codec<? extends ChunkGenerator>> GENERATORS = DeferredRegister
		.create(Registries.CHUNK_GENERATOR, McRemix.ID);
	private static final DeferredRegister<Codec<? extends BiomeSource>> BIOME_SOURCES = DeferredRegister
		.create(Registries.BIOME_SOURCE, McRemix.ID);

	public static final RegistryObject<Codec<MoonChunkGenerator>> GENERATOR = GENERATORS.register("moon",
		() -> MoonChunkGenerator.CODEC);
	public static final RegistryObject<Codec<MoonBiomeSource>> BIOME_SOURCE = BIOME_SOURCES.register("moon",
		() -> MoonBiomeSource.CODEC);

	/** The moon's grey dust, a block or three deep over the highlands. */
	public static final BlockEntry<RegolithBlock> REGOLITH = REGISTRATE.block("regolith", RegolithBlock::new)
		.initialProperties(() -> Blocks.SAND)
		.properties(p -> p.mapColor(MapColor.COLOR_LIGHT_GRAY).sound(SoundType.SAND).strength(0.5f))
		.simpleItem()
		.register();

	/** The darker dust of the plains, ground out of the basalt under it. */
	public static final BlockEntry<RegolithBlock> DARK_REGOLITH = REGISTRATE.block("dark_regolith", RegolithBlock::new)
		.initialProperties(() -> Blocks.SAND)
		.properties(p -> p.mapColor(MapColor.COLOR_GRAY).sound(SoundType.SAND).strength(0.5f))
		.simpleItem()
		.register();

	/** The white-grey crystalline rock of the highlands: mined, it breaks into cobbled anorthosite. */
	public static final BlockEntry<Block> ANORTHOSITE = rock("anorthosite", () -> Blocks.STONE);
	public static final BlockEntry<Block> COBBLED_ANORTHOSITE = rock("cobbled_anorthosite", () -> Blocks.COBBLESTONE);
	public static final BlockEntry<StairBlock> COBBLED_ANORTHOSITE_STAIRS = stairs("cobbled_anorthosite",
		COBBLED_ANORTHOSITE, () -> Blocks.COBBLESTONE_STAIRS);
	public static final BlockEntry<SlabBlock> COBBLED_ANORTHOSITE_SLAB = slab("cobbled_anorthosite",
		() -> Blocks.COBBLESTONE_SLAB);
	public static final BlockEntry<WallBlock> COBBLED_ANORTHOSITE_WALL = wall("cobbled_anorthosite",
		() -> Blocks.COBBLESTONE_WALL);
	public static final BlockEntry<Block> POLISHED_ANORTHOSITE = rock("polished_anorthosite",
		() -> Blocks.POLISHED_DIORITE);
	public static final BlockEntry<StairBlock> POLISHED_ANORTHOSITE_STAIRS = stairs("polished_anorthosite",
		POLISHED_ANORTHOSITE, () -> Blocks.POLISHED_DIORITE_STAIRS);
	public static final BlockEntry<SlabBlock> POLISHED_ANORTHOSITE_SLAB = slab("polished_anorthosite",
		() -> Blocks.POLISHED_DIORITE_SLAB);
	public static final BlockEntry<Block> ANORTHOSITE_BRICKS = rock("anorthosite_bricks", () -> Blocks.STONE_BRICKS);
	public static final BlockEntry<StairBlock> ANORTHOSITE_BRICK_STAIRS = stairs("anorthosite_brick",
		ANORTHOSITE_BRICKS, () -> Blocks.STONE_BRICK_STAIRS);
	public static final BlockEntry<SlabBlock> ANORTHOSITE_BRICK_SLAB = slab("anorthosite_brick",
		() -> Blocks.STONE_BRICK_SLAB);
	public static final BlockEntry<WallBlock> ANORTHOSITE_BRICK_WALL = wall("anorthosite_brick",
		() -> Blocks.STONE_BRICK_WALL);

	/**
	 * The metal of an iron meteorite ({@link com.mcremix.moon.Meteorite}; 0.160.0), cut to half blocks where one lies in
	 * its crater. Tougher than iron: there is a sixteenth of nickel in it.
	 */
	public static final BlockEntry<IronMeteoriteBlock> IRON_METEORITE = REGISTRATE
		.block("iron_meteorite", IronMeteoriteBlock::new)
		.initialProperties(() -> Blocks.IRON_BLOCK)
		.properties(p -> p.mapColor(MapColor.COLOR_GRAY).sound(SoundType.NETHERITE_BLOCK)
			.requiresCorrectToolForDrops().strength(6f, 8f))
		.simpleItem()
		.register();
	/** Pieces of one lying loose in and round its crater, one to three to a block, each its own item. */
	public static final BlockEntry<MeteoriticIronBlock> METEORITIC_IRON = REGISTRATE
		.block("meteoritic_iron", MeteoriticIronBlock::new)
		.properties(p -> p.mapColor(MapColor.COLOR_GRAY).strength(0f).sound(SoundType.NETHERITE_BLOCK).noCollission()
			.noOcclusion().offsetType(BlockBehaviour.OffsetType.XZ).pushReaction(PushReaction.DESTROY))
		.simpleItem()
		.register();
	/** Dust the impact melted, frozen to dark glass round the meteorite. */
	public static final BlockEntry<Block> IMPACT_GLASS = REGISTRATE.block("impact_glass", Block::new)
		.initialProperties(() -> Blocks.STONE)
		.properties(p -> p.mapColor(MapColor.TERRACOTTA_CYAN).sound(SoundType.GLASS).requiresCorrectToolForDrops()
			.strength(1f, 2f))
		.simpleItem()
		.register();
	/** What carbon monoxide leaves of meteoritic iron once its nickel is gone: osmium and iridium, with cobalt. */
	public static final ItemEntry<Item> METEORITE_RESIDUE = REGISTRATE.item("meteorite_residue", Item::new).register();

	/** Helium-3 from the moon's dust burnt under Create's boilers (0.54.0, Taran's card: fuel for a fusion heater). */
	public static final BlockEntry<FusionHeaterBlock> FUSION_HEATER = REGISTRATE
		.block("fusion_heater", FusionHeaterBlock::new)
		.initialProperties(() -> Blocks.IRON_BLOCK)
		.properties(p -> p.mapColor(MapColor.METAL)
			.sound(SoundType.NETHERITE_BLOCK)
			.requiresCorrectToolForDrops()
			.strength(5f, 6f)
			.lightLevel(FusionHeaterBlock::lightLevel))
		.onRegister(block -> BoilerHeater.REGISTRY.register(block, FusionHeaterBlock::boilerHeat))
		.simpleItem()
		.register();

	public static final BlockEntityEntry<FusionHeaterBlockEntity> FUSION_HEATER_BE = REGISTRATE
		.blockEntity("fusion_heater", FusionHeaterBlockEntity::new)
		.validBlocks(FUSION_HEATER)
		.register();

	private static BlockEntry<Block> rock(String id, Supplier<Block> like) {
		return REGISTRATE.block(id, Block::new)
			.initialProperties(like::get)
			.properties(p -> p.mapColor(MapColor.QUARTZ))
			.simpleItem()
			.register();
	}

	private static BlockEntry<StairBlock> stairs(String family, BlockEntry<Block> full, Supplier<Block> like) {
		return REGISTRATE.block(family + "_stairs", p -> new StairBlock(() -> full.getDefaultState(), p))
			.initialProperties(like::get)
			.properties(p -> p.mapColor(MapColor.QUARTZ))
			.simpleItem()
			.register();
	}

	private static BlockEntry<SlabBlock> slab(String family, Supplier<Block> like) {
		return REGISTRATE.block(family + "_slab", SlabBlock::new)
			.initialProperties(like::get)
			.properties(p -> p.mapColor(MapColor.QUARTZ))
			.simpleItem()
			.register();
	}

	private static BlockEntry<WallBlock> wall(String family, Supplier<Block> like) {
		return REGISTRATE.block(family + "_wall", WallBlock::new)
			.initialProperties(like::get)
			.properties(p -> p.mapColor(MapColor.QUARTZ))
			.simpleItem()
			.register();
	}

	/** Ilmenite in smooth basalt, the mod's own ore, in beds under the plains. */
	public static BlockState ilmeniteOre() {
		return ModOres.ore(Mineral.ILMENITE, Host.SMOOTH_BASALT).defaultBlockState();
	}

	/** The moon's own titanium ore, at the hearts of its ilmenite beds (0.54.0). */
	public static BlockState armalcoliteOre() {
		return ModOres.ore(Mineral.ARMALCOLITE, Host.SMOOTH_BASALT).defaultBlockState();
	}

	public static void register(IEventBus modBus) {
		GENERATORS.register(modBus);
		BIOME_SOURCES.register(modBus);
	}
}
