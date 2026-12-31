package com.mcremix.registry;

import static com.mcremix.McRemix.REGISTRATE;

import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;

import com.mcremix.McRemix;
import com.mcremix.pockets.CrystalClusterBlock;
import com.mcremix.pockets.LooseCrystalBlock;
import com.mcremix.pockets.PocketKind;
import com.mcremix.pockets.PocketPieces;
import com.mcremix.pockets.PocketStructure;
import com.mcremix.pockets.ShowpieceBlock;
import com.mcremix.uv.MineralCrustBlock;
import com.tterrag.registrate.util.entry.BlockEntry;
import com.tterrag.registrate.util.entry.ItemEntry;

import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemNameBlockItem;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

/**
 * The crystal pockets (0.170.0; Taran, 2026-12-31: "Are you able to make the useless ores like a treasure hunt?"): the
 * eight minerals a player has little use for, each grown into crystals in sealed hollows of its own, with a trail of
 * clues to every one.
 * <ul>
 * <li><b>Clusters</b> ({@link CrystalClusterBlock}) of the eight and of rock crystal, in three sizes, on a pocket's
 * walls.</li>
 * <li><b>Loose crystals</b> ({@link LooseCrystalBlock}): the minerals' own items lying on the ground, downhill of a
 * pocket's outcrop and in the caves about it.</li>
 * <li><b>Showpieces</b> ({@link ShowpieceBlock}), one in each pocket, that ring the notes of a scale.</li>
 * <li><b>Ochres</b>, what six of the ores rust to, staining the rock over and near a pocket
 * ({@link MineralCrustBlock}).</li>
 * </ul>
 * Where pockets lie and what leads to them is {@link PocketStructure}'s and {@link PocketPieces}', what happens as one is
 * found {@link com.mcremix.pockets.PocketFinds}'. Models, loot, recipes and text come from tools/gen_pockets.py, the
 * shapes from tools/shape_pockets.py, the textures from tools/art_pockets.py and the sounds from
 * tools/gen_pocket_sounds.py.
 */
public class ModPockets {
	private static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, McRemix.ID);
	private static final DeferredRegister<ParticleType<?>> PARTICLES = DeferredRegister.create(Registries.PARTICLE_TYPE,
		McRemix.ID);
	private static final DeferredRegister<StructureType<?>> STRUCTURES = DeferredRegister.create(Registries.STRUCTURE_TYPE,
		McRemix.ID);
	private static final DeferredRegister<StructurePieceType> PIECES = DeferredRegister.create(Registries.STRUCTURE_PIECE,
		McRemix.ID);

	/** Rock struck near a pocket's hollow, ringing. */
	public static final RegistryObject<SoundEvent> HOLLOW_RING = sound("pocket.hollow_ring");
	/** A pocket's wall broken through for the first time. */
	public static final RegistryObject<SoundEvent> POCKET_FOUND = sound("pocket.found");
	/** A showpiece's note, at the C the lowest one rings. */
	public static final RegistryObject<SoundEvent> SHOWPIECE_NOTE = sound("showpiece.note");

	/** A star of light off a crystal's face: its speed is its colour ({@link com.mcremix.pockets.Glints}). */
	public static final RegistryObject<SimpleParticleType> CRYSTAL_GLINT = PARTICLES.register("crystal_glint",
		() -> new SimpleParticleType(false));

	public static final RegistryObject<StructureType<PocketStructure>> POCKET = STRUCTURES.register("crystal_pocket",
		() -> () -> PocketStructure.CODEC);
	public static final RegistryObject<StructurePieceType> TRAIL = piece("pocket_trail", PocketPieces.Trail::new);
	public static final RegistryObject<StructurePieceType> OUTCROP = piece("pocket_outcrop", PocketPieces.Outcrop::new);
	public static final RegistryObject<StructurePieceType> THREAD = piece("pocket_thread", PocketPieces.Thread::new);
	public static final RegistryObject<StructurePieceType> CAVITY = piece("pocket_cavity", PocketPieces.Cavity::new);

	private static final Map<PocketKind, MapColor> COLOURS = new EnumMap<>(Map.of(
		PocketKind.NATIVE_BISMUTH, MapColor.TERRACOTTA_WHITE, PocketKind.CALAVERITE, MapColor.GOLD,
		PocketKind.WOLFRAMITE, MapColor.TERRACOTTA_BLACK, PocketKind.ARSENOPYRITE, MapColor.QUARTZ,
		PocketKind.MOLYBDENITE, MapColor.METAL, PocketKind.STIBNITE, MapColor.COLOR_LIGHT_GRAY,
		PocketKind.BARITE, MapColor.COLOR_ORANGE, PocketKind.CELESTINE, MapColor.COLOR_LIGHT_BLUE));

	/** The clusters by name: each mineral's, and {@code rock_crystal}'s. */
	private static final Map<String, BlockEntry<CrystalClusterBlock>> CLUSTERS = new LinkedHashMap<>();
	private static final Map<PocketKind, BlockEntry<LooseCrystalBlock>> LOOSE = new EnumMap<>(PocketKind.class);
	private static final Map<PocketKind, BlockEntry<ShowpieceBlock>> SHOWPIECES = new EnumMap<>(PocketKind.class);
	private static final Map<String, BlockEntry<MineralCrustBlock>> OCHRES = new LinkedHashMap<>();

	static {
		for (PocketKind kind : PocketKind.values())
			CLUSTERS.put(kind.id(), clusterBlock(kind.id(), COLOURS.get(kind), kind.glint));
		CLUSTERS.put("rock_crystal", clusterBlock("rock_crystal", MapColor.QUARTZ, 0xF4F8FF));
		for (PocketKind kind : PocketKind.values())
			SHOWPIECES.put(kind, showpieceBlock(kind));
		for (PocketKind kind : PocketKind.values())
			LOOSE.put(kind, looseBlock(kind));
		ochre("antimony_ochre", MapColor.SAND);
		ochre("bismuth_ochre", MapColor.COLOR_LIGHT_GREEN);
		ochre("tungstic_ochre", MapColor.COLOR_YELLOW);
		ochre("molybdic_ochre", MapColor.COLOR_YELLOW);
		ochre("scorodite", MapColor.GLOW_LICHEN);
		ochre("mustard_gold", MapColor.TERRACOTTA_YELLOW);
	}

	private static BlockEntry<CrystalClusterBlock> clusterBlock(String name, MapColor colour, int glint) {
		return REGISTRATE.block(name + "_cluster", p -> new CrystalClusterBlock(p, glint))
			.properties(p -> p.mapColor(colour).sound(SoundType.AMETHYST_CLUSTER).strength(1f).noOcclusion()
				.lightLevel(CrystalClusterBlock::light).pushReaction(PushReaction.DESTROY))
			.simpleItem()
			.register();
	}

	private static BlockEntry<LooseCrystalBlock> looseBlock(PocketKind kind) {
		return REGISTRATE.block("loose_" + kind.id(), p -> new LooseCrystalBlock(p, kind.glint))
			.properties(p -> p.mapColor(COLOURS.get(kind)).sound(SoundType.AMETHYST_CLUSTER).strength(0).noCollission()
				.noOcclusion().pushReaction(PushReaction.DESTROY))
			.register();
	}

	private static BlockEntry<ShowpieceBlock> showpieceBlock(PocketKind kind) {
		return REGISTRATE.block(kind.id() + "_showpiece", p -> new ShowpieceBlock(p, kind))
			.properties(p -> p.mapColor(COLOURS.get(kind)).sound(SoundType.AMETHYST_CLUSTER).strength(0.8f).noOcclusion()
				.lightLevel(state -> ShowpieceBlock.LIGHT))
			.simpleItem()
			.register();
	}

	private static void ochre(String name, MapColor colour) {
		OCHRES.put(name, REGISTRATE.block(name, MineralCrustBlock::new)
			.properties(p -> p.mapColor(colour).sound(SoundType.GRAVEL).strength(0.2f).noCollission()
				.pushReaction(PushReaction.DESTROY))
			.addLayer(() -> RenderType::cutout)
			.simpleItem()
			.register());
	}

	/** A mineral's item: set down it is a crystal lying loose, one to three to a block. */
	static ItemEntry<Item> mineral(PocketKind kind) {
		return REGISTRATE.<Item>item(kind.id(), p -> new ItemNameBlockItem(LOOSE.get(kind).get(), p)).register();
	}

	public static CrystalClusterBlock cluster(PocketKind kind) {
		return CLUSTERS.get(kind.id()).get();
	}

	/** What grows between a pocket's own crystals ({@link PocketKind#company}). */
	public static CrystalClusterBlock company(PocketKind kind) {
		return CLUSTERS.get(kind.company).get();
	}

	/** Every kind of cluster by name: the eight minerals' and {@code rock_crystal}'s. */
	public static Map<String, BlockEntry<CrystalClusterBlock>> clusters() {
		return CLUSTERS;
	}

	public static LooseCrystalBlock loose(PocketKind kind) {
		return LOOSE.get(kind).get();
	}

	public static ShowpieceBlock showpiece(PocketKind kind) {
		return SHOWPIECES.get(kind).get();
	}

	/** Every ochre by name. */
	public static Map<String, BlockEntry<MineralCrustBlock>> ochres() {
		return OCHRES;
	}

	private static RegistryObject<SoundEvent> sound(String name) {
		return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(McRemix.asResource(name)));
	}

	private static RegistryObject<StructurePieceType> piece(String name, StructurePieceType.ContextlessType type) {
		return PIECES.register(name, () -> type);
	}

	public static void register(IEventBus modBus) {
		SOUNDS.register(modBus);
		PARTICLES.register(modBus);
		STRUCTURES.register(modBus);
		PIECES.register(modBus);
	}
}
