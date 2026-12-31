package com.mcremix.pockets;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;

import com.mcremix.McRemix;
import com.mcremix.gametest.GT;
import com.mcremix.gametest.TestPlayer;
import com.mcremix.ores.Host;
import com.mcremix.ores.Rocks;
import com.mcremix.registry.ModPockets;
import com.mojang.authlib.GameProfile;

import net.minecraft.advancements.Advancement;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;
import net.minecraft.world.level.biome.MultiNoiseBiomeSourceParameterLists;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.chunk.UpgradeData;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.NoiseRouter;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.PlayLevelSoundEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * The crystal pockets (0.170.0; Taran, 2026-12-31: "Are you able to make the useless ores like a treasure hunt? Maybe give
 * them things that indicate their presence and finding them should feel like a satisfying discovery"): a trail of loose
 * crystals on dry land, an outcrop, a thread that leads all the way down to a sealed dry room of crystals with one
 * showpiece somebody can walk up to, the ring of the rock round it, and the find itself.
 */
@GameTestHolder(McRemix.ID)
@PrefixGameTestTemplate(false)
public class PocketTests {
	/** A batch of their own, so that they move no other test on the test grid. */
	static final String BATCH = "pockets";
	private static final long SEED = 0x170C4A7L;

	private static ResourceLocation id(String path) {
		return new ResourceLocation(McRemix.ID, path);
	}

	private static Hollow hollow(PocketKind kind, int n) {
		return new Hollow(kind, SEED * 31 + 977L * n + kind.ordinal(), 0.37 * n);
	}

	private static Item mineral(PocketKind kind) {
		return ForgeRegistries.ITEMS.getValue(new ResourceLocation(kind.mineral.drop));
	}

	// ------------------------------------------------------------------------------------------------ the room

	/**
	 * Every kind's room is one piece, big enough to walk into and well inside its grid, with solid rock all round it, and a
	 * thread comes in beside a spot somebody can stand on.
	 */
	@GameTest(template = GT.PLATFORM, batch = BATCH, timeoutTicks = 200)
	public static void aRoomIsShutAllRound(GameTestHelper h) {
		for (PocketKind kind : PocketKind.values())
			for (int n = 0; n < 12; n++) {
				Hollow hollow = hollow(kind, n);
				String which = kind + " " + n;
				h.assertTrue(hollow.open.length >= 150 && hollow.open.length <= 700, which + " should be a room to walk round "
					+ "in, has " + hollow.open.length + " open blocks");
				Hollow.Entry entry = hollow.entry(Math.cos(n), Math.sin(n));
				Lining lining = new Lining(hollow, entry);
				Set<Integer> reached = new HashSet<>(Set.of(hollow.open[0]));
				Deque<Integer> next = new ArrayDeque<>(reached);
				while (!next.isEmpty()) {
					int at = next.poll();
					for (Direction side : Direction.values()) {
						int beside = at + Hollow.step(side);
						if (hollow.out(beside) == 0) {
							if (reached.add(beside))
								next.add(beside);
							continue;
						}
						BlockState wall = lining.wall(beside);
						h.assertTrue(hollow.out(beside) == 1 && wall != null && wall.isSolidRender(h.getLevel(), BlockPos.ZERO),
							which + " should have solid rock beside it at " + Hollow.offset(beside) + ", has " + wall);
						h.assertTrue(Rocks.isOre(kind.mineral, wall) || wall.is(Lining.rock(kind.rock).getBlock())
							|| kind == PocketKind.CALAVERITE, which + " should have walls of its own rock and ore, not " + wall);
					}
				}
				h.assertTrue(reached.size() == hollow.open.length, which + " should be one room");
				h.assertTrue(hollow.out(entry.wall()) == 1 && hollow.floor(entry.inside()), which
					+ " should have its thread come in beside a place to stand");
			}
		h.succeed();
	}

	/**
	 * Every crystal stands on a side of the room with the space it needs in front of it, one showpiece stands on the floor,
	 * and somebody who breaks in where the thread ends can walk up to it.
	 */
	@GameTest(template = GT.PLATFORM, batch = BATCH, timeoutTicks = 200)
	public static void crystalsLineARoomAndLeaveAWayThrough(GameTestHelper h) {
		for (PocketKind kind : PocketKind.values()) {
			double minerals = 0;
			for (int n = 0; n < 12; n++) {
				Hollow hollow = hollow(kind, n);
				Hollow.Entry entry = hollow.entry(Math.cos(n), Math.sin(n));
				Lining lining = new Lining(hollow, entry);
				String which = kind + " " + n;
				int showpieces = 0, big = 0, clusters = 0;
				Set<Direction> ways = EnumSet.noneOf(Direction.class);
				for (int at : hollow.open) {
					BlockState state = lining.inside(at);
					if (state.is(ModPockets.showpiece(kind))) {
						showpieces++;
						h.assertTrue(hollow.floor(at) && at == lining.showpiece, which + "'s showpiece should stand on the floor");
					} else if (state.getBlock() instanceof CrystalClusterBlock cluster) {
						Direction facing = state.getValue(CrystalClusterBlock.FACING);
						int size = state.getValue(CrystalClusterBlock.SIZE), front = at + Hollow.step(facing);
						h.assertTrue(cluster == ModPockets.cluster(kind) || cluster == ModPockets.company(kind), which + " should grow "
							+ "its own crystals, not " + state);
						h.assertTrue(hollow.out(at - Hollow.step(facing)) == 1, which + "'s crystals should stand on its rock");
						h.assertTrue(size < 3 || hollow.out(front) == 0 && !(lining.inside(front).getBlock() instanceof CrystalClusterBlock),
							which + "'s big crystals should have open space before them");
						ways.add(facing);
						clusters++;
						big += size == 3 ? 1 : 0;
						if (cluster == ModPockets.cluster(kind))
							minerals += size == 1 ? 1 : size == 2 ? 2.5 : 6;
					} else if (state.getBlock() instanceof LooseCrystalBlock) {
						h.assertTrue(hollow.floor(at), which + "'s loose crystals should lie on its floor");
						minerals += state.getValue(LooseCrystalBlock.PIECES);
					} else
						h.assertTrue(state.isAir(), which + " should hold nothing else, holds " + state);
				}
				for (int at = 0; at < Hollow.blocks(); at++)
					if (hollow.out(at) == 1 && Rocks.isOre(kind.mineral, lining.wall(at)))
						minerals++;
				h.assertTrue(showpieces == 1, which + " should have one showpiece, has " + showpieces);
				// a low room is all floor and roof
				h.assertTrue(clusters >= 30 && big >= 4 && ways.size() >= (kind.form == PocketKind.Form.LOW ? 2 : 5), which
					+ " should be lined all round, big crystals too: " + clusters + " clusters, " + big + " big, " + ways);
				h.assertTrue(walk(hollow, lining, entry.inside(), lining.showpiece), which + " should leave a way to its showpiece");
			}
			h.assertTrue(minerals / 12 > 110 && minerals / 12 < 420, "a pocket of " + kind + " should be worth finding and not a "
				+ "mine, gives " + minerals / 12);
		}
		h.succeed();
	}

	/** Whether somebody two blocks tall can walk, climb a block and drop down from one spot on the floor to beside another. */
	private static boolean walk(Hollow hollow, Lining lining, int from, int to) {
		int up = Hollow.step(Direction.UP);
		Set<Integer> reached = new HashSet<>(Set.of(from));
		Deque<Integer> next = new ArrayDeque<>(reached);
		while (!next.isEmpty()) {
			int at = next.poll();
			for (Direction side : Direction.Plane.HORIZONTAL) {
				int beside = at + Hollow.step(side);
				if (beside == to || beside + up == to || beside - up == to)
					return true;
				if (!stands(hollow, lining, beside)) {
					beside += up;
					if (!stands(hollow, lining, beside) || !passes(hollow, lining, at + 2 * up))
						continue;
				}
				while (passes(hollow, lining, beside - up))
					beside -= up;
				if (reached.add(beside))
					next.add(beside);
			}
		}
		return false;
	}

	private static boolean stands(Hollow hollow, Lining lining, int at) {
		return passes(hollow, lining, at) && passes(hollow, lining, at + Hollow.step(Direction.UP));
	}

	private static boolean passes(Hollow hollow, Lining lining, int at) {
		return hollow.out(at) == 0 && (lining.inside(at).isAir() || lining.inside(at).getBlock() instanceof LooseCrystalBlock);
	}

	// ------------------------------------------------------------------------------------------------ where they lie

	/** The overworld's own land, with a world's worth of hills, seas and caves and no chunk of it made. */
	private record Land(RegistryAccess registries, ChunkGenerator generator, RandomState random, long seed,
		LevelHeightAccessor heights, ServerLevel level) {
		static Land of(GameTestHelper h, long seed, int bottom) {
			RegistryAccess registries = h.getLevel().registryAccess();
			ChunkGenerator generator = new NoiseBasedChunkGenerator(MultiNoiseBiomeSource.createFromPreset(registries
				.registryOrThrow(Registries.MULTI_NOISE_BIOME_SOURCE_PARAMETER_LIST)
				.getHolderOrThrow(MultiNoiseBiomeSourceParameterLists.OVERWORLD)), registries
				.registryOrThrow(Registries.NOISE_SETTINGS).getHolderOrThrow(NoiseGeneratorSettings.OVERWORLD));
			return new Land(registries, generator, RandomState.create(registries.asGetterLookup(),
				NoiseGeneratorSettings.OVERWORLD, seed), seed, LevelHeightAccessor.create(bottom, 320 - bottom), h.getLevel());
		}

		/** The same land with rock of another make under it. */
		Land through(DensityFunction rock) {
			NoiseGeneratorSettings own = registries.registryOrThrow(Registries.NOISE_SETTINGS)
				.getOrThrow(NoiseGeneratorSettings.OVERWORLD);
			NoiseRouter ways = own.noiseRouter();
			NoiseRouter through = new NoiseRouter(ways.barrierNoise(), ways.fluidLevelFloodednessNoise(), ways.fluidLevelSpreadNoise(),
				ways.lavaNoise(), ways.temperature(), ways.vegetation(), ways.continents(), ways.erosion(), ways.depth(), ways.ridges(),
				ways.initialDensityWithoutJaggedness(), rock, ways.veinToggle(), ways.veinRidged(), ways.veinGap());
			return new Land(registries, generator, RandomState.create(new NoiseGeneratorSettings(own.noiseSettings(),
				own.defaultBlock(), own.defaultFluid(), through, own.surfaceRule(), own.spawnTarget(), own.seaLevel(),
				own.disableMobGeneration(), own.aquifersEnabled(), own.oreVeinsEnabled(), own.useLegacyRandomSource()),
				registries.lookupOrThrow(Registries.NOISE), seed), seed, heights, level);
		}

		PocketStructure structure(String name) {
			return (PocketStructure) registries.registryOrThrow(Registries.STRUCTURE).getOptional(id(name)).orElseThrow();
		}

		StructureStart start(PocketStructure structure, ChunkPos chunk) {
			return structure.generate(registries, generator, generator.getBiomeSource(), random, level.getStructureManager(), seed,
				chunk, 0, heights, structure.biomes()::contains);
		}

		int ground(int x, int z) {
			return generator.getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, heights, random);
		}
	}

	private static <T> List<T> pieces(StructureStart start, Class<T> type) {
		return start.getPieces().stream().filter(type::isInstance).map(type::cast).toList();
	}

	/**
	 * Over the overworld's own land each kind finds places enough, its outcrop on dry ground, its loose crystals on dry
	 * ground no higher than that and thinner the further off, a thread from the one down to the other, and the room under
	 * solid rock and over the bottom of the world.
	 */
	@GameTest(template = GT.PLATFORM, batch = BATCH, timeoutTicks = 1200)
	public static void everyKindFindsItsPlaces(GameTestHelper h) {
		Land land = Land.of(h, 20261231L, -64);
		int sea = land.generator.getSeaLevel();
		Map<PocketKind, Integer> found = new EnumMap<>(PocketKind.class);
		for (PocketKind kind : PocketKind.values()) {
			PocketStructure structure = land.structure(kind.id() + "_pocket");
			h.assertTrue(structure.kind == kind && !structure.deep, kind + "'s structure should be its own");
			int crumbs = 0, dry = 0;
			for (int n = 0; n < 500 && found.getOrDefault(kind, 0) < 6; n++) {
				ChunkPos chunk = new ChunkPos((n % 25) * 23 - 280, (n / 25) * 23 - 220 + kind.ordinal());
				StructureStart start = land.start(structure, chunk);
				if (!start.isValid())
					continue;
				found.merge(kind, 1, Integer::sum);
				String which = kind + " at " + chunk;
				PocketPieces.Outcrop outcrop = pieces(start, PocketPieces.Outcrop.class).get(0);
				PocketPieces.Cavity cavity = pieces(start, PocketPieces.Cavity.class).get(0);
				BlockPos top = outcrop.middle(), middle = cavity.middle();
				h.assertTrue(top.getY() > sea + 1 && top.getY() == land.ground(top.getX(), top.getZ()), which
					+ "'s outcrop should stand on dry ground, is at " + top);
				double aside = Math.hypot(top.getX() - middle.getX(), top.getZ() - middle.getZ());
				h.assertTrue(aside > 8 && aside < 16.5, which + "'s room should be a little aside of its outcrop, is " + aside);
				int roof = middle.getY() + Hollow.RISE - Hollow.SHELL;
				h.assertTrue(land.ground(middle.getX(), middle.getZ()) - roof >= 12 && middle.getY() - Hollow.RISE > -64, which
					+ "'s room should be under rock, is at " + middle);
				h.assertTrue(start.getPieces().get(start.getPieces().size() - 1) == cavity, which + "'s room should be laid last");
				Vein thread = pieces(start, PocketPieces.Thread.class).get(0).vein();
				h.assertTrue(joined(thread, top.below(2), middle.offset(Hollow.offset(cavity.entry().wall()))), which
					+ "'s thread should lead without a break from its outcrop to its room");
				for (PocketPieces.Trail trail : pieces(start, PocketPieces.Trail.class)) {
					int[] heaps = trail.crumbs();
					for (int i = 0; i < heaps.length; i += 3) {
						crumbs++;
						double far = Math.hypot(heaps[i] - top.getX(), heaps[i + 1] - top.getZ());
						h.assertTrue(far < 70 && heaps[i + 2] >= 1 && heaps[i + 2] <= 3, which + "'s crystals should lie near, "
							+ heaps[i + 2] + " are " + far + " off");
						dry += land.ground(heaps[i], heaps[i + 1]) >= sea ? 1 : 0;
					}
				}
			}
			h.assertTrue(found.getOrDefault(kind, 0) == 6, kind + " should find 6 places in 500 tries, found " + found.get(kind));
			h.assertTrue(crumbs > 6 * 12 && dry > 0.9 * crumbs, kind + " should have loose crystals to follow on dry land, " + dry
				+ " heaps of " + crumbs + " for six outcrops");
		}
		h.succeed();
	}

	/** Whether a thread's blocks join two places, side to side all the way. */
	private static boolean joined(Vein vein, BlockPos from, BlockPos to) {
		if (!vein.has(from) || !vein.has(to))
			return false;
		Set<BlockPos> reached = new HashSet<>(Set.of(from));
		Deque<BlockPos> next = new ArrayDeque<>(reached);
		while (!next.isEmpty()) {
			BlockPos at = next.poll();
			if (at.equals(to))
				return true;
			for (Direction side : Direction.values()) {
				BlockPos beside = at.relative(side);
				if (vein.has(beside) && reached.add(beside))
					next.add(beside);
			}
		}
		return false;
	}

	/**
	 * Laid chunk by chunk, in no order, in ground as the world makes it, full of caves and springs: the room comes out whole,
	 * dry and shut, every crystal on something that holds it, and loose crystals and stained rock lie about the outcrop.
	 */
	@GameTest(template = GT.PLATFORM, batch = BATCH, timeoutTicks = 2400)
	public static void aPocketComesOutWholeInRealGround(GameTestHelper h) {
		Land land = Land.of(h, 5L, -64);
		ServerLevel level = h.getLevel();
		for (PocketKind kind : PocketKind.values()) {
			PocketStructure structure = land.structure(kind.id() + "_pocket");
			StructureStart start = StructureStart.INVALID_START;
			for (int n = 0; n < 900 && !start.isValid(); n++)
				start = land.start(structure, new ChunkPos(2000 + 400 * kind.ordinal() + (n % 30) * 11, 3000 + (n / 30) * 11));
			h.assertTrue(start.isValid(), kind + " should find a place in 900 tries");
			PocketPieces.Outcrop outcrop = pieces(start, PocketPieces.Outcrop.class).get(0);
			PocketPieces.Cavity cavity = pieces(start, PocketPieces.Cavity.class).get(0);
			BoundingBox box = new BoundingBox(outcrop.getBoundingBox().minX(), cavity.getBoundingBox().minY(),
				outcrop.getBoundingBox().minZ(), outcrop.getBoundingBox().maxX(), outcrop.getBoundingBox().maxY(),
				outcrop.getBoundingBox().maxZ());
			box.encapsulate(cavity.getBoundingBox());
			List<ChunkPos> chunks = ground(land, level, box);
			Collections.shuffle(chunks, new Random(kind.ordinal()));
			for (ChunkPos chunk : chunks) {
				BoundingBox here = new BoundingBox(chunk.getMinBlockX(), -63, chunk.getMinBlockZ(), chunk.getMaxBlockX(), 319,
					chunk.getMaxBlockZ());
				start.placeInChunk(level, level.structureManager(), land.generator, level.random, here, chunk);
			}
			whole(h, level, kind, cavity);
			surfaced(h, level, kind, outcrop);
		}
		h.succeed();
	}

	/** Copies the land's ground into the test world over a box, springs in its rock here and there, and tells its chunks. */
	private static List<ChunkPos> ground(Land land, ServerLevel level, BoundingBox box) {
		List<ChunkPos> chunks = new ArrayList<>();
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		// it is made off this thread, which waits for it, so it may ask the level nothing: it is told there are no structures
		StructureManager bare = new StructureManager(level, level.getServer().getWorldData().worldGenOptions(), null) {
			@Override
			public List<StructureStart> startsForStructure(ChunkPos chunk, Predicate<Structure> wanted) {
				return List.of();
			}
		};
		ChunkPos.rangeClosed(new ChunkPos(box.minX() >> 4, box.minZ() >> 4), new ChunkPos(box.maxX() >> 4, box.maxZ() >> 4))
			.forEach(chunk -> {
				chunks.add(chunk);
				ProtoChunk made = new ProtoChunk(chunk, UpgradeData.EMPTY, level, land.registries.registryOrThrow(Registries.BIOME), null);
				land.generator.fillFromNoise(Runnable::run, Blender.empty(), land.random, bare, made).join();
				LevelChunk real = level.getChunk(chunk.x, chunk.z);
				for (int y = Math.max(-56, box.minY()); y <= box.maxY(); y++)
					for (int x = 0; x < 16; x++)
						for (int z = 0; z < 16; z++) {
							BlockState state = made.getBlockState(pos.set(x, y, z));
							if (state.is(Blocks.STONE) && Math.floorMod((chunk.x * 16 + x) * 7 + y * 3 + (chunk.z * 16 + z) * 5, 61) == 0)
								state = Blocks.WATER.defaultBlockState();
							real.getSection(real.getSectionIndex(y)).setBlockState(x, y & 15, z, state, false);
						}
				Heightmap.primeHeightmaps(real, EnumSet.allOf(Heightmap.Types.class));
			});
		return chunks;
	}

	private static void whole(GameTestHelper h, ServerLevel level, PocketKind kind, PocketPieces.Cavity cavity) {
		Hollow hollow = cavity.hollow();
		int showpieces = 0;
		for (int at = 0; at < Hollow.blocks(); at++) {
			if (hollow.out(at) > 1)
				continue;
			BlockPos pos = cavity.middle().offset(Hollow.offset(at));
			BlockState state = level.getBlockState(pos), meant = hollow.out(at) == 0 ? cavity.lining().inside(at) : cavity.lining().wall(at);
			h.assertTrue(state == meant, kind + "'s room should be whole at " + pos + ": " + meant + ", not " + state);
			if (hollow.out(at) == 0) {
				h.assertTrue(state.canSurvive(level, pos), kind + "'s " + state + " at " + pos + " should have something to stand on");
				showpieces += state.is(ModPockets.showpiece(kind)) ? 1 : 0;
			}
		}
		h.assertTrue(showpieces == 1, kind + "'s room should have its showpiece");
	}

	private static void surfaced(GameTestHelper h, ServerLevel level, PocketKind kind, PocketPieces.Outcrop outcrop) {
		BoundingBox box = outcrop.getBoundingBox();
		Block ochre = kind.ochre == null ? null : ModPockets.ochres().get(kind.ochre).get(), rock = Lining.rock(kind.rock).getBlock();
		int standing = 0, ore = 0, stained = 0, loose = 0, grown = 0;
		for (BlockPos pos : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
			BlockState state = level.getBlockState(pos);
			boolean open = level.canSeeSky(pos.above());
			if (state.is(rock) && open)
				standing++;
			if (Rocks.isOre(kind.mineral, state))
				ore++;
			if (ochre != null && state.is(ochre))
				stained++;
			if (state.is(ModPockets.loose(kind)))
				loose++;
			if (state.is(ModPockets.cluster(kind)))
				grown++;
			if (!state.isAir())
				h.assertTrue(state.canSurvive(level, pos), kind + "'s " + state + " at " + pos + " should have something to stand on");
		}
		h.assertTrue(standing + ore >= 12 && ore >= 4, kind + "'s outcrop should stand out: " + standing + " of bare rock, " + ore
			+ " of ore");
		h.assertTrue(ochre == null || stained >= 5, kind + "'s outcrop should be stained, " + stained + " are");
		h.assertTrue(loose >= 3, kind + " should have loose crystals about its outcrop, has " + loose);
	}

	/** Every land has two kinds or more under it, and the sea, the shores and the caves none. */
	@GameTest(template = GT.PLATFORM, batch = BATCH)
	public static void everyLandHidesTwoKindsOrMore(GameTestHelper h) {
		var biomes = h.getLevel().registryAccess().registryOrThrow(Registries.BIOME);
		Set<ResourceLocation> bare = new HashSet<>();
		for (var none : List.of(Biomes.BEACH, Biomes.SNOWY_BEACH, Biomes.STONY_SHORE, Biomes.RIVER, Biomes.FROZEN_RIVER,
			Biomes.DEEP_DARK, Biomes.DRIPSTONE_CAVES, Biomes.LUSH_CAVES))
			bare.add(none.location());
		biomes.holders().filter(biome -> biome.is(BiomeTags.IS_OVERWORLD)).forEach(biome -> {
			ResourceLocation name = biome.key().location();
			long kinds = java.util.Arrays.stream(PocketKind.values()).filter(kind -> over(biome, kind)).count();
			if (biome.is(BiomeTags.IS_OCEAN) || bare.contains(name))
				h.assertTrue(kinds == 0, "nobody should look for an outcrop in " + name);
			else if (name.getNamespace().equals("minecraft"))
				h.assertTrue(kinds >= 2, name + " should have two kinds or more, has " + kinds);
		});
		h.succeed();
	}

	private static boolean over(Holder<Biome> biome, PocketKind kind) {
		return biome.is(TagKey.create(Registries.BIOME, id("has_structure/" + kind.id() + "_pocket")));
	}

	/**
	 * In a world as deep as Esoterra: Depths makes it, calaverite, half gold, has no pocket under the land, as no gold lies in
	 * the Upper Caves there (Taran, 2026-11-30); the others have theirs, and none of the deep kind is in a world without
	 * those layers.
	 */
	@GameTest(template = GT.PLATFORM, batch = BATCH, timeoutTicks = 400)
	public static void calaveriteKeepsToTheWastelandWithDepths(GameTestHelper h) {
		Land deep = Land.of(h, 20261231L, -784), plain = Land.of(h, 20261231L, -64);
		Map<String, Integer> found = new HashMap<>();
		for (int n = 0; n < 120; n++) {
			ChunkPos chunk = new ChunkPos((n % 12) * 23 - 280, (n / 12) * 23 - 220);
			for (String name : List.of("calaverite_pocket", "arsenopyrite_pocket")) {
				if (deep.start(deep.structure(name), chunk).isValid())
					found.merge("deep " + name, 1, Integer::sum);
				if (plain.start(plain.structure(name), chunk).isValid())
					found.merge("plain " + name, 1, Integer::sum);
			}
			h.assertFalse(plain.start(plain.structure("calaverite_pocket_deep"), chunk).isValid(),
				"no pocket should lie deeper than the world goes");
		}
		h.assertTrue(!found.containsKey("deep calaverite_pocket") && found.containsKey("plain calaverite_pocket")
			&& found.containsKey("deep arsenopyrite_pocket"), "with the deep layers calaverite alone should leave the land: " + found);
		h.succeed();
	}

	/**
	 * Down in the Wasteland a pocket has no outcrop: it lies in solid rock near a cave, and one of its threads comes out there.
	 * The rock here is a stand-in for Depths' own, tunnels a good way apart through nothing else.
	 */
	@GameTest(template = GT.PLATFORM, batch = BATCH, timeoutTicks = 400)
	public static void aDeepPocketShowsInACave(GameTestHelper h) {
		DensityFunction tunnels = new DensityFunction.SimpleFunction() {
			@Override
			public double compute(FunctionContext at) {
				return Math.min(1, Math.hypot(Math.floorMod(at.blockY(), 56) - 28, Math.floorMod(at.blockZ(), 72) - 36) - 7);
			}

			@Override
			public double minValue() {
				return -7;
			}

			@Override
			public double maxValue() {
				return 1;
			}

			@Override
			public KeyDispatchDataCodec<? extends DensityFunction> codec() {
				throw new UnsupportedOperationException("never saved");
			}
		};
		Land deep = Land.of(h, 20261231L, -784).through(tunnels);
		PocketStructure structure = deep.structure("calaverite_pocket_deep");
		h.assertTrue(structure.deep && structure.kind == PocketKind.CALAVERITE, "the deep pocket should be calaverite's");
		int found = 0;
		for (int n = 0; n < 60; n++) {
			StructureStart start = deep.start(structure, new ChunkPos((n % 12) * 13 - 80, (n / 12) * 13 - 30));
			if (!start.isValid())
				continue;
			found++;
			PocketPieces.Cavity cavity = pieces(start, PocketPieces.Cavity.class).get(0);
			BlockPos middle = cavity.middle();
			h.assertTrue(middle.getY() >= PocketStructure.DEEP_MIN && middle.getY() <= PocketStructure.DEEP_MAX, "it should lie in the "
				+ "Wasteland, is at " + middle);
			h.assertTrue(pieces(start, PocketPieces.Outcrop.class).isEmpty() && pieces(start, PocketPieces.Trail.class).isEmpty(),
				"nothing of it should show on the land");
			for (int at : cavity.hollow().open)
				h.assertTrue(tunnels.compute(point(middle.offset(Hollow.offset(at)))) > 0, "its room should be in solid rock");
			boolean shows = pieces(start, PocketPieces.Thread.class).stream().anyMatch(thread -> thread.vein().blocks.keySet()
				.longStream().anyMatch(at -> tunnels.compute(point(BlockPos.of(at))) <= 0));
			h.assertTrue(shows, "one of the threads of the pocket at " + middle + " should come out in a cave");
		}
		h.assertTrue(found >= 12, "one chunk in five or more should have room for a pocket near its caves, " + found + " of 60 do");
		h.succeed();
	}

	private static DensityFunction.FunctionContext point(BlockPos pos) {
		return new DensityFunction.SinglePointContext(pos.getX(), pos.getY(), pos.getZ());
	}

	// ------------------------------------------------------------------------------------------------ the find

	/** Every sound played while something is done, and at what pitch. */
	private static Map<ResourceLocation, List<Float>> heard(Runnable what) {
		Map<ResourceLocation, List<Float>> heard = new HashMap<>();
		java.util.function.Consumer<PlayLevelSoundEvent.AtPosition> listener = event -> heard.computeIfAbsent(
			event.getSound().value().getLocation(), k -> new ArrayList<>()).add(event.getNewPitch());
		MinecraftForge.EVENT_BUS.addListener(net.minecraftforge.eventbus.api.EventPriority.LOWEST, false,
			PlayLevelSoundEvent.AtPosition.class, listener);
		try {
			what.run();
		} finally {
			MinecraftForge.EVENT_BUS.unregister(listener);
		}
		return heard;
	}

	/**
	 * Rock near a pocket rings when a player breaks it, higher the nearer; the last block between them and the room opens it
	 * once and for all, with a chime and an advancement for whoever did it; and one who comes in after is told too.
	 */
	@GameTest(template = GT.PLATFORM, batch = BATCH)
	public static void theRockRingsAndThePocketOpensOnce(GameTestHelper h) {
		ServerLevel level = h.getLevel();
		BlockPos middle = h.absolutePos(new BlockPos(8, 0, 8)).offset(-3000, 40, 5000);
		PocketPieces.Cavity cavity = new PocketPieces.Cavity(PocketKind.STIBNITE, SEED, middle, 0.4, 1, 0,
			PocketPieces.Cavity.CLUES);
		ServerPlayer miner = player(h, "miner"), friend = player(h, "friend");
		BlockState stone = Blocks.STONE.defaultBlockState();
		BlockPos wall = middle.offset(Hollow.offset(cavity.entry().wall())), inside = middle.offset(Hollow.offset(cavity.entry().inside()));

		h.assertTrue(heard(() -> PocketFinds.struck(level, cavity, middle.offset(0, 19, 0), stone, miner)).isEmpty(),
			"rock far from the room should not ring");
		// from the outside in, along the thread's side: the pitch only climbs
		List<Float> pitches = new ArrayList<>();
		for (int far = PocketFinds.HEARD + 1; far > 1; far--) {
			BlockPos at = wall.offset(far, 0, 0);
			if (cavity.out(at) <= 1)
				continue;
			PocketFinds.rest();
			heard(() -> PocketFinds.struck(level, cavity, at, stone, miner)).getOrDefault(id("pocket.hollow_ring"), List.of())
				.forEach(pitches::add);
		}
		h.assertTrue(pitches.size() >= 5, "the rock should ring all the way in, rang " + pitches);
		for (int n = 1; n < pitches.size(); n++)
			h.assertTrue(pitches.get(n) > pitches.get(n - 1), "and higher the nearer: " + pitches);
		PocketFinds.rest();
		h.assertTrue(heard(() -> PocketFinds.struck(level, cavity, wall.offset(3, 0, 0), Blocks.OAK_PLANKS.defaultBlockState(), miner))
			.isEmpty(), "a plank should not ring");
		h.assertFalse(PocketFinds.Opened.of(level).has(cavity), "the pocket should still be shut");

		var chimes = heard(() -> PocketFinds.struck(level, cavity, wall, stone, miner));
		h.assertTrue(chimes.getOrDefault(id("pocket.found"), List.of()).size() == 1 && PocketFinds.Opened.of(level).has(cavity),
			"breaking through should open it with a chime, heard " + chimes);
		h.assertTrue(heard(() -> {
			PocketFinds.struck(level, cavity, wall.offset(3, 0, 0), stone, miner);
			PocketFinds.struck(level, cavity, wall.above(), stone, miner);
			PocketFinds.look(friend, cavity, inside);
		}).isEmpty(), "an open pocket should be quiet");
		for (String name : List.of("pockets/root", "pockets/any", "pockets/stibnite")) {
			Advancement advancement = level.getServer().getAdvancements().getAdvancement(id(name));
			h.assertTrue(advancement != null && miner.getAdvancements().getOrStartProgress(advancement).isDone()
				&& friend.getAdvancements().getOrStartProgress(advancement).isDone(), name + " should be both players' now");
		}
		Advancement all = level.getServer().getAdvancements().getAdvancement(id("pockets/all"));
		h.assertFalse(miner.getAdvancements().getOrStartProgress(all).isDone(), "one of eight is not all of them");
		for (PocketKind kind : PocketKind.values())
			PocketFoundTrigger.INSTANCE.trigger(miner, kind);
		h.assertTrue(miner.getAdvancements().getOrStartProgress(all).isDone(), "and eight of eight are");
		miner.getAdvancements().stopListening();
		friend.getAdvancements().stopListening();
		h.succeed();
	}

	/** A player as good as a real one, as a made-up one earns no advancements. */
	private static ServerPlayer player(GameTestHelper h, String name) {
		MinecraftServer server = h.getLevel().getServer();
		ServerPlayer player = new ServerPlayer(server, h.getLevel(), new GameProfile(UUID.randomUUID(), name));
		new ServerGamePacketListenerImpl(server, new Connection(PacketFlow.SERVERBOUND), player);
		return player;
	}

	/** Somebody who comes on a pocket without breaking a block of it opens it by being in it. */
	@GameTest(template = GT.PLATFORM, batch = BATCH)
	public static void beingInAPocketOpensIt(GameTestHelper h) {
		ServerLevel level = h.getLevel();
		PocketPieces.Cavity cavity = new PocketPieces.Cavity(PocketKind.BARITE, SEED + 1, h.absolutePos(BlockPos.ZERO).offset(-3500,
			40, 5000), 1, 0, 1, PocketPieces.Cavity.CLUES);
		ServerPlayer player = player(h, "caver");
		BlockPos wall = cavity.middle().offset(Hollow.offset(cavity.entry().wall()));
		PocketFinds.look(player, cavity, wall);
		h.assertFalse(PocketFinds.Opened.of(level).has(cavity), "beside it is not in it");
		var chimes = heard(() -> PocketFinds.look(player, cavity, cavity.middle().offset(Hollow.offset(cavity.entry().inside()))));
		h.assertTrue(PocketFinds.Opened.of(level).has(cavity) && chimes.containsKey(id("pocket.found")), "in it is: " + chimes);
		player.getAdvancements().stopListening();
		h.succeed();
	}

	// ------------------------------------------------------------------------------------------------ the crystals

	/** The eight showpieces ring a scale, one note each, when used, when struck, and each time redstone comes on. */
	@GameTest(template = GT.PLATFORM, batch = BATCH)
	public static void showpiecesRingAScale(GameTestHelper h) {
		int[] major = { 0, 2, 4, 5, 7, 9, 11, 12 };
		TestPlayer player = GT.player(h, new BlockPos(1, 2, 1));
		for (PocketKind kind : PocketKind.values()) {
			int n = kind.ordinal();
			BlockPos at = new BlockPos(2 + n, 2, 4);
			h.setBlock(at, ModPockets.showpiece(kind));
			float note = (float) Math.pow(2, major[n] / 12.0);
			for (Runnable way : List.<Runnable>of(() -> GT.click(h, player, at, Direction.NORTH, 0.5, ItemStack.EMPTY),
				() -> h.getBlockState(at).attack(h.getLevel(), h.absolutePos(at), player),
				() -> h.setBlock(at.south(), Blocks.REDSTONE_BLOCK))) {
				List<Float> notes = heard(way).getOrDefault(id("showpiece.note"), List.of());
				h.assertTrue(notes.size() == 1 && Math.abs(notes.get(0) - note) < 1e-4, kind + " should ring " + note + " once, rang "
					+ notes);
			}
			h.assertFalse(heard(() -> h.setBlock(at.south(), Blocks.AIR)).containsKey(id("showpiece.note")), "and not as it goes off");
			List<ItemStack> drops = GT.breakWith(h, at, new ItemStack(Items.WOODEN_SWORD));
			h.assertTrue(drops.size() == 1 && drops.get(0).is(ModPockets.showpiece(kind).asItem()), "it should always come away "
				+ "whole, gave " + drops);
		}
		h.succeed();
	}

	/**
	 * A cluster gives its mineral, more the bigger it is, and itself whole with Silk Touch, one for each size; one used on
	 * another makes it bigger; and it comes off with the block it stands on.
	 */
	@GameTest(template = GT.PLATFORM, batch = BATCH)
	public static void clustersGrowAndGiveByTheirSize(GameTestHelper h) {
		ServerLevel level = h.getLevel();
		BlockPos on = new BlockPos(4, 2, 4), at = on.above();
		ItemStack pick = new ItemStack(Items.IRON_PICKAXE), silk = new ItemStack(Items.IRON_PICKAXE);
		silk.enchant(Enchantments.SILK_TOUCH, 1);
		TestPlayer player = GT.player(h, new BlockPos(1, 2, 1));
		for (PocketKind kind : PocketKind.values()) {
			CrystalClusterBlock cluster = ModPockets.cluster(kind);
			h.setBlock(on, Blocks.STONE);
			int[][] gives = { { 1, 1 }, { 2, 3 }, { 5, 7 } };
			for (int size = 1; size <= 3; size++) {
				GT.click(h, player, size == 1 ? on : at, Direction.UP, 0.5, new ItemStack(cluster));
				BlockState state = h.getBlockState(at);
				h.assertTrue(state.is(cluster) && state.getValue(CrystalClusterBlock.SIZE) == size, "one more should make it " + size
					+ ", it is " + state);
				for (int n = 0; n < 20; n++) {
					int given = Block.getDrops(state, level, h.absolutePos(at), null, null, pick).stream()
						.filter(drop -> drop.is(mineral(kind))).mapToInt(ItemStack::getCount).sum();
					h.assertTrue(given >= gives[size - 1][0] && given <= gives[size - 1][1], state + " should give "
						+ gives[size - 1][0] + " to " + gives[size - 1][1] + ", gave " + given);
				}
				List<ItemStack> whole = Block.getDrops(state, level, h.absolutePos(at), null, null, silk);
				h.assertTrue(whole.size() == 1 && whole.get(0).is(cluster.asItem()) && whole.get(0).getCount() == size,
					"Silk Touch should give it back whole, gave " + whole);
			}
			ItemStack fourth = new ItemStack(cluster);
			GT.click(h, player, at, Direction.UP, 0.5, fourth);
			h.assertTrue(h.getBlockState(at).getValue(CrystalClusterBlock.SIZE) == 3, "it should grow no bigger than that");
			h.setBlock(at.above(), Blocks.AIR);
			h.setBlock(on, Blocks.AIR);
			h.assertTrue(h.getBlockState(at).isAir(), "it should come off with its rock");
			level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(
				h.absolutePos(at)).inflate(3)).forEach(net.minecraft.world.entity.Entity::discard);
		}
		h.succeed();
	}

	/** Each mineral is set down as crystals lying loose, up to three to a block, and comes up again as many. */
	@GameTest(template = GT.PLATFORM, batch = BATCH)
	public static void mineralsLieLooseOnTheGround(GameTestHelper h) {
		TestPlayer player = GT.player(h, new BlockPos(1, 2, 1));
		BlockPos ground = new BlockPos(4, 1, 4), at = ground.above();
		for (PocketKind kind : PocketKind.values()) {
			for (int count = 1; count <= 3; count++) {
				GT.click(h, player, count == 1 ? ground : at, Direction.UP, 0.5, new ItemStack(mineral(kind)));
				BlockState state = h.getBlockState(at);
				h.assertTrue(state.is(ModPockets.loose(kind)) && state.getValue(LooseCrystalBlock.PIECES) == count, count + " of "
					+ mineral(kind) + " should lie there, there is " + state);
			}
			List<ItemStack> drops = GT.breakWith(h, at, ItemStack.EMPTY);
			h.assertTrue(drops.size() == 1 && drops.get(0).is(mineral(kind)) && drops.get(0).getCount() == 3, "three should come up, "
				+ "came " + drops);
			h.assertTrue(mineral(kind).getDefaultInstance().is(net.minecraft.tags.ItemTags.create(id("crystal_pocket_minerals"))),
				mineral(kind) + " should be tagged as one of the eight");
		}
		h.succeed();
	}

	/** Every ochre grinds up into something, and the rock of a pocket is one its ore can be in. */
	@GameTest(template = GT.PLATFORM, batch = BATCH)
	public static void ochresAreGroundForColour(GameTestHelper h) {
		ModPockets.ochres().forEach((name, ochre) -> h.assertFalse(GT.craftInInventory(h, ochre.get()).isEmpty(), name
			+ " should be good for something"));
		for (PocketKind kind : PocketKind.values()) {
			h.assertTrue(kind.mineral.hosts.equals(List.of(kind.rock)), kind + "'s ore should be in its own rock");
			h.assertTrue(kind.ochre == null || ModPockets.ochres().containsKey(kind.ochre), kind + " should have its ochre");
		}
		h.assertTrue(Lining.rock(Host.VEIN_QUARTZ).is(com.mcremix.registry.ModOres.VEIN_QUARTZ.get()), "vein quartz is a block");
		h.succeed();
	}
}
