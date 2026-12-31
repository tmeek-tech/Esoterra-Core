package com.mcremix.ores;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.mcremix.McRemix;
import com.mcremix.gametest.GT;
import com.mcremix.ores.Formation.Mode;
import com.mcremix.ores.Formation.Spec;
import com.mcremix.registry.ModEarths;
import com.mcremix.registry.ModItems;
import com.mcremix.registry.ModOres;
import com.simibubi.create.AllItems;
import com.simibubi.create.AllRecipeTypes;
import com.simibubi.create.content.processing.recipe.ProcessingOutput;
import com.simibubi.create.content.processing.recipe.ProcessingRecipe;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.BuiltinStructures;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.pieces.PiecesContainer;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * An ore gives its own mineral and nothing else, and what used to come out beside it has a source of its own (0.169.0;
 * Taran, 2026-12-31: "Can you make sphalerite the only mineral that comes out of sphalerite ore? Give the secondary
 * minerals their own ores", and "I should say give them sources"): what each ore drops and crushes into, a deposit in the
 * ground for every mineral that was the odd extra in another's, with Esoterra: Depths' layers and without, and the shapes
 * the new ones have: celestine's hollows, the red seam high in the salt, and no ore in what somebody built.
 */
@GameTestHolder(McRemix.ID)
@PrefixGameTestTemplate(false)
public class SourceTests {
	/** A batch of their own, so that they move no other test on the test grid ({@link NetherQuartzTests#BATCH}). */
	static final String BATCH = "sources";
	private static final long SEED = 0x5EED0F0AEL;
	private static final Body.Climate ANYWHERE = (x, z) -> true;

	/** What was the odd extra in another mineral's ore until 0.169.0, and whose. */
	private static final Map<Mineral, List<Mineral>> MOVED = new LinkedHashMap<>();
	static {
		for (Mineral spar : List.of(Mineral.FLUORITE, Mineral.BARITE, Mineral.CELESTINE))
			MOVED.put(spar, List.of(Mineral.SPHALERITE, Mineral.GALENA));
		for (Mineral grain : List.of(Mineral.NATIVE_BISMUTH, Mineral.WOLFRAMITE, Mineral.HEAVY_SAND, Mineral.COLUMBITE))
			MOVED.put(grain, List.of(Mineral.CASSITERITE));
		MOVED.put(Mineral.MOLYBDENITE, List.of(Mineral.CHALCOPYRITE));
		for (Mineral sulfide : List.of(Mineral.ARSENOPYRITE, Mineral.STIBNITE, Mineral.CALAVERITE))
			MOVED.put(sulfide, List.of(Mineral.GOLD_QUARTZ));
		MOVED.put(Mineral.BORAX, List.of()); // these two out of plain rock salt
		MOVED.put(Mineral.SYLVITE, List.of());
	}

	private static Item drop(Mineral mineral) {
		return ForgeRegistries.ITEMS.getValue(new ResourceLocation(mineral.drop));
	}

	/** Every ore block, and what it is the ore of. */
	private static Map<Block, Item> ores() {
		Map<Block, Item> ores = new LinkedHashMap<>();
		for (Mineral mineral : Mineral.values())
			for (Host host : mineral.hosts)
				ores.put(ModOres.ore(mineral, host), drop(mineral));
		ores.put(ModOres.BAUXITE_ORE.get(), ModItems.BAUXITE.get());
		ores.put(ModOres.ROCK_SALT.get(), ModItems.SALT.get());
		ores.put(ModOres.CELESTINE_CLUSTER.get(), ModEarths.CELESTINE.get());
		return ores;
	}

	/** A few of a formation's bodies, wherever the biomes would have them. */
	private static List<Body> bodies(GameTestHelper h, Formation formation, int count) {
		List<Body> found = new ArrayList<>();
		for (int i = 0; i < 80 && found.size() < count; i++) {
			Body body = Body.plan(formation, SEED, i, 0, 3, ANYWHERE);
			if (body != null)
				found.add(body);
		}
		h.assertTrue(found.size() == count, formation + " should have bodies in some of 80 cells, found " + found.size());
		return found;
	}

	/**
	 * Mined with a pickaxe or a shovel, with Fortune or without, every ore gives its own mineral and nothing else; and
	 * crushed or milled it gives that and experience.
	 */
	@GameTest(template = GT.PLATFORM, batch = BATCH, timeoutTicks = 200)
	public static void anOreGivesItsOwnMineralAlone(GameTestHelper h) {
		ServerLevel level = h.getLevel();
		BlockPos at = h.absolutePos(new BlockPos(4, 2, 4));
		List<ItemStack> tools = new ArrayList<>();
		for (Item tool : List.of(Items.IRON_PICKAXE, Items.IRON_SHOVEL))
			for (int fortune : new int[] { 0, 3 }) {
				ItemStack stack = new ItemStack(tool);
				if (fortune > 0)
					stack.enchant(Enchantments.BLOCK_FORTUNE, fortune);
				tools.add(stack);
			}
		Map<Block, Item> ores = ores();
		ores.forEach((ore, mineral) -> {
			int given = 0;
			for (ItemStack tool : tools)
				for (int n = 0; n < 60; n++)
					for (ItemStack drop : Block.getDrops(ore.defaultBlockState(), level, at, null, null, tool)) {
						h.assertTrue(drop.is(mineral), ore + " should give nothing but " + mineral + ", gave " + drop);
						given += drop.getCount();
					}
			h.assertTrue(given > 0, ore + " should give " + mineral);
		});

		int crushed = 0;
		for (Recipe<?> recipe : level.getRecipeManager().getRecipes()) {
			if (!(recipe instanceof ProcessingRecipe<?> process) || recipe.getType() != AllRecipeTypes.CRUSHING.getType()
				&& recipe.getType() != AllRecipeTypes.MILLING.getType() || process.getIngredients().isEmpty())
				continue;
			for (Map.Entry<Block, Item> ore : ores.entrySet()) {
				if (!process.getIngredients().get(0).test(new ItemStack(ore.getKey())))
					continue;
				crushed++;
				for (ProcessingOutput out : process.getRollableResults())
					h.assertTrue(out.getStack().is(ore.getValue()) || AllItems.EXP_NUGGET.isIn(out.getStack()),
						recipe.getId() + " should make nothing of " + ore.getKey() + " but " + ore.getValue()
							+ " and experience, makes " + out.getStack());
			}
		}
		h.assertTrue(crushed > ores.size() / 2, "most ores should crush, " + crushed + " of " + ores.size() + " do");
		h.succeed();
	}

	/**
	 * Every mineral that was the odd extra in another's ore lies in a deposit that holds a fair number of it, in a world
	 * as deep as vanilla's and in one with Esoterra: Depths' layers and element caves; and no ore it came out of names it
	 * any more, but for the river sand that heavy sand still settles in as blocks of its own.
	 */
	@GameTest(template = GT.PLATFORM, batch = BATCH, timeoutTicks = 400)
	public static void whatCameOutOfOthersOresHasASourceOfItsOwn(GameTestHelper h) {
		for (Mineral mineral : MOVED.keySet()) {
			for (boolean depths : new boolean[] { false, true }) {
				int bottom = depths ? Formation.Galleries.BOTTOM : Formation.UpperCaves.FLOOR;
				int sources = 0;
				for (Formation formation : Formation.values()) {
					Spec s = formation.spec;
					if (!OreBodies.drawnIn(s, bottom, 319) || OreBodies.leftToCaves(s, depths))
						continue;
					if (s.mineral != mineral && s.trace != mineral && s.accessory != mineral)
						continue;
					sources++;
					// the ground such a body lies in: sand if it is the soft kind, else rock its mineral takes
					Host host = mineral.hosts.get(0);
					BlockState ground = s.soft ? Blocks.SAND.defaultBlockState() : s.matrix != null
						|| !mineral.occursIn(Host.STONE) ? Blocks.DEEPSLATE.defaultBlockState() : Blocks.STONE.defaultBlockState();
					Block ore = s.matrix != null || s.soft ? ModOres.ore(mineral, host) : Rocks.ore(mineral, ground).getBlock();
					int held = 0;
					List<Body> bodies = bodies(h, formation, 6);
					for (Body body : bodies)
						for (int x = body.minX; x <= body.maxX; x++)
							for (int z = body.minZ; z <= body.maxZ; z++)
								for (int v = body.minV; body.reaches(x, z) && v <= body.maxV; v++) {
									int what = body.at(x, v, z, v, s.mode == Mode.DEPTH ? v : Body.NO_DEPTH);
									BlockState placed = what == Body.NONE ? null : body.place(what, ground, depths);
									if (placed != null && placed.is(ore))
										held++;
								}
					h.assertTrue(held >= 12 * bodies.size(), formation + " should hold a fair number of " + mineral + ", holds "
						+ held + " blocks in " + bodies.size() + " bodies");
				}
				h.assertTrue(sources > 0, mineral + " should have a source of its own " + (depths ? "with" : "without")
					+ " Esoterra: Depths' layers");
			}
			for (Mineral other : MOVED.get(mineral))
				for (Formation formation : Formation.values()) {
					Spec s = formation.spec;
					h.assertTrue(s.mineral != other || s.accessory != mineral && s.trace != mineral
						|| formation == Formation.STREAM_TIN, formation + " should hold no " + mineral);
				}
		}
		// emerald, which spodumene's ore gave now and then as the beryl it is, has vanilla's ore
		var biomes = h.getLevel().registryAccess().registryOrThrow(Registries.BIOME);
		h.assertTrue(biomes.getOrThrow(Biomes.WINDSWEPT_HILLS).getGenerationSettings().features()
			.get(GenerationStep.Decoration.UNDERGROUND_ORES.ordinal()).stream()
			.anyMatch(f -> f.is(new ResourceLocation("minecraft", "ore_emerald"))), "emerald should lie under the hills");
		h.succeed();
	}

	/**
	 * With Esoterra: Depths' layers no gold lies in the Upper Caves (Taran, 2026-11-30), and calaverite is half gold: it is
	 * then in the Wasteland alone, and without those layers under the mountains as gold quartz is.
	 */
	@GameTest(template = GT.PLATFORM, batch = BATCH)
	public static void calaveriteKeepsOutOfTheUpperCavesWithDepths(GameTestHelper h) {
		int bottom = Formation.Galleries.BOTTOM, floor = Formation.UpperCaves.FLOOR;
		h.assertTrue(OreBodies.drawnIn(Formation.CALAVERITE.spec, floor, 319)
			&& !OreBodies.drawnIn(Formation.CALAVERITE.spec, bottom, 319),
			"the Upper Caves should hold calaverite only without the deep layers");
		h.assertTrue(!OreBodies.drawnIn(Formation.CALAVERITE_DEEP.spec, floor, 319)
			&& OreBodies.drawnIn(Formation.CALAVERITE_DEEP.spec, bottom, 319), "and the Wasteland only with them");
		for (Formation formation : Formation.values())
			h.assertTrue(formation.spec.mineral != Mineral.CALAVERITE || formation == Formation.CALAVERITE
				|| formation == Formation.CALAVERITE_DEEP, formation + " should hold no calaverite");
		for (int i = -30; i < 30; i++) {
			Body throat = Body.plan(Formation.CALAVERITE_DEEP, SEED, i, 0, 3, ANYWHERE);
			h.assertTrue(throat == null || throat.minV >= -640 && throat.maxV <= -497,
				"a throat in the Wasteland should lie in it, y -640 to -497, not " + (throat == null ? "" : throat.minV + " to "
					+ throat.maxV));
		}
		h.succeed();
	}

	/** Barite, borax and the rest keep to the biomes their real ones are found under; heavy sand to the beaches. */
	@GameTest(template = GT.PLATFORM, batch = BATCH)
	public static void theNewDepositsKeepToTheirBiomes(GameTestHelper h) {
		var biomes = h.getLevel().registryAccess().registryOrThrow(Registries.BIOME);
		record In(Formation formation, List<ResourceKey<Biome>> in, List<ResourceKey<Biome>> out) {}
		for (In in : List.of(
			new In(Formation.HEAVY_SAND, List.of(Biomes.BEACH, Biomes.SNOWY_BEACH), List.of(Biomes.DESERT, Biomes.RIVER, Biomes.PLAINS)),
			new In(Formation.BARITE, List.of(Biomes.DESERT, Biomes.BADLANDS, Biomes.SAVANNA, Biomes.PLAINS), List.of(Biomes.SWAMP, Biomes.TAIGA)),
			new In(Formation.BORAX, List.of(Biomes.DESERT, Biomes.BADLANDS), List.of(Biomes.PLAINS, Biomes.SAVANNA)),
			new In(Formation.WOLFRAMITE, List.of(Biomes.TAIGA, Biomes.WINDSWEPT_HILLS), List.of(Biomes.DESERT)),
			new In(Formation.NATIVE_BISMUTH, List.of(Biomes.TAIGA, Biomes.WINDSWEPT_HILLS), List.of(Biomes.DESERT)),
			new In(Formation.MOLYBDENITE, List.of(Biomes.WINDSWEPT_HILLS), List.of(Biomes.PLAINS)),
			new In(Formation.ARSENOPYRITE, List.of(Biomes.WINDSWEPT_HILLS), List.of(Biomes.PLAINS)),
			new In(Formation.CALAVERITE, List.of(Biomes.BADLANDS, Biomes.WINDSWEPT_HILLS), List.of(Biomes.PLAINS)))) {
			for (ResourceKey<Biome> biome : in.in())
				h.assertTrue(is(biomes.getHolderOrThrow(biome), in.formation()), in.formation() + " should favour "
					+ biome.location());
			for (ResourceKey<Biome> biome : in.out())
				h.assertFalse(is(biomes.getHolderOrThrow(biome), in.formation()), in.formation() + " should not favour "
					+ biome.location());
		}
		Body sand = bodies(h, Formation.HEAVY_SAND, 1).get(0);
		h.assertTrue(sand.place(Body.MAIN, Blocks.SAND.defaultBlockState()) == Rocks.ore(Mineral.HEAVY_SAND, Host.SAND),
			"heavy sand should lie in the sand");
		for (Block rock : List.of(Blocks.STONE, Blocks.SANDSTONE, Blocks.GRAVEL, Blocks.WATER, Blocks.GRASS_BLOCK))
			h.assertTrue(sand.place(Body.MAIN, rock.defaultBlockState()) == null, "and leave " + rock + " as it is");
		h.succeed();
	}

	private static boolean is(Holder<Biome> biome, Formation formation) {
		return biome.is(formation.spec.biomes);
	}

	/**
	 * Red sylvite runs in a seam a block or two thick near the top of the salt, broken into patches, with salt over it:
	 * the last things to settle out of a drying sea lie on what settled first.
	 */
	@GameTest(template = GT.PLATFORM, batch = BATCH, timeoutTicks = 200)
	public static void sylviteRunsHighInTheSalt(GameTestHelper h) {
		BlockState stone = Blocks.STONE.defaultBlockState();
		for (Body bed : bodies(h, Formation.ROCK_SALT, 4)) {
			int salt = 0, sylvite = 0, with = 0, columns = 0;
			for (int x = bed.minX; x <= bed.maxX; x++)
				for (int z = bed.minZ; z <= bed.maxZ; z++) {
					// down from the bed's top: a bed set by depth counts downward
					int top = Integer.MIN_VALUE, thick = 0, seam = 0;
					for (int v = bed.minV; v <= bed.maxV; v++) {
						int what = bed.at(x, 60 - v, z, v, v);
						if (what == Body.NONE)
							continue;
						if (top == Integer.MIN_VALUE)
							top = v;
						thick++;
						if (what == Body.MAIN) {
							seam++;
							h.assertTrue(v > top && v <= top + 3, "sylvite should run just under the salt's top, " + top
								+ " down, not lie " + v + " down");
						}
					}
					if (thick == 0)
						continue;
					h.assertTrue(seam <= 2, "the seam should be a block or two thick, is " + seam);
					columns++;
					salt += thick - seam;
					sylvite += seam;
					with += seam > 0 ? 1 : 0;
				}
			h.assertTrue(with > columns / 8 && with < columns * 3 / 4, "the seam should be broken into patches, is in " + with
				+ " of " + columns + " columns");
			h.assertTrue(sylvite * 3 < salt, "a bed should be mostly plain salt: " + salt + " to " + sylvite + " sylvite");
			h.assertTrue(bed.place(Body.MAIN, stone) == Rocks.ore(Mineral.SYLVITE, Host.ROCK_SALT)
				&& bed.place(Body.ROCK, stone).is(ModOres.ROCK_SALT.get())
				&& bed.place(Body.MAIN, Blocks.SAND.defaultBlockState()) == null, "both should take the rock and leave the sand");
		}
		h.succeed();
	}

	/**
	 * A celestine geode is a hollow closed off all round by its own limestone, so no water runs in, with ore only on its
	 * walls; it takes rock, ground, water and lava, and nothing somebody built, nor an amethyst geode's shell.
	 */
	@GameTest(template = GT.PLATFORM, batch = BATCH, timeoutTicks = 200)
	public static void geodesAreClosedHollowsLinedWithCelestine(GameTestHelper h) {
		for (Body geode : bodies(h, Formation.CELESTINE, 6)) {
			int hollow = 0, ore = 0, bare = 0;
			for (int x = geode.minX; x <= geode.maxX; x++)
				for (int z = geode.minZ; z <= geode.maxZ; z++)
					for (int y = geode.minV; y <= geode.maxV; y++) {
						int what = geode.at(x, y, z, y, Body.NO_DEPTH);
						boolean faces = false;
						for (Direction side : Direction.values()) {
							int beside = geode.at(x + side.getStepX(), y + side.getStepY(), z + side.getStepZ(),
								y + side.getStepY(), Body.NO_DEPTH);
							faces |= beside == Body.HOLLOW;
							h.assertTrue(what != Body.HOLLOW || beside != Body.NONE, "a geode should be closed at " + x + ", "
								+ y + ", " + z + " to the " + side);
						}
						if (what == Body.HOLLOW)
							hollow++;
						else if (what == Body.MAIN) {
							ore++;
							h.assertTrue(faces, "celestine should line the hollow, not lie in the rock at " + x + ", " + y + ", " + z);
						} else if (what == Body.ROCK && faces)
							bare++;
					}
			h.assertTrue(hollow > 60 && hollow < 1500, "a geode should be a hollow to stand in, " + hollow + " blocks of air");
			h.assertTrue(ore > 20 && ore < 3 * bare && bare < 4 * ore, "about half its walls should be celestine, " + ore
				+ " are and " + bare + " are bare");
		}
		Body geode = bodies(h, Formation.CELESTINE, 1).get(0);
		BlockState limestone = ForgeRegistries.BLOCKS.getValue(Host.LIMESTONE.block).defaultBlockState();
		for (Block taken : List.of(Blocks.STONE, Blocks.DIRT, Blocks.GRAVEL, Blocks.WATER, Blocks.LAVA,
			ModOres.ore(Mineral.CHALCOPYRITE, Host.STONE))) {
			h.assertTrue(geode.place(Body.HOLLOW, taken.defaultBlockState()) == Blocks.CAVE_AIR.defaultBlockState(),
				"a geode's hollow should take " + taken);
			if (taken != ModOres.ore(Mineral.CHALCOPYRITE, Host.STONE))
				h.assertTrue(geode.place(Body.ROCK, taken.defaultBlockState()) == limestone && geode.place(Body.MAIN,
					taken.defaultBlockState()) == Rocks.ore(Mineral.CELESTINE, Host.LIMESTONE), "and its walls too");
		}
		for (Block left : List.of(Blocks.OAK_PLANKS, Blocks.GLASS, Blocks.CHEST, Blocks.CALCITE, Blocks.SMOOTH_BASALT,
			Blocks.BEDROCK))
			for (int what : new int[] { Body.HOLLOW, Body.ROCK, Body.MAIN })
				h.assertTrue(geode.place(what, left.defaultBlockState()) == null, "a geode should leave " + left + " as it is");
		h.succeed();
	}

	/**
	 * Drawn far from the tests in stone full of springs, a geode is dry, and pale blue crystals stand on its floor, walls
	 * and roof, each on a block that holds it, more of them on the ore than on bare limestone.
	 */
	@GameTest(template = GT.PLATFORM, batch = BATCH, timeoutTicks = 400)
	public static void crystalsGrowOnAGeodesWalls(GameTestHelper h) {
		ServerLevel level = h.getLevel();
		Body geode = near(h, Formation.CELESTINE, 20000, -20000);
		ChunkPos chunk = new ChunkPos(new BlockPos((int) Math.floor(geode.cx), 0, (int) Math.floor(geode.cz)));
		int lo = geode.minV - 1, hi = geode.maxV + 1;
		fill(level, chunk, lo, hi, (x, y, z) -> Math.floorMod(x + 2 * y + 3 * z, 5) == 0 ? Blocks.WATER : Blocks.STONE);

		OreBodies.draw(level, chunk);

		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		int air = 0, onOre = 0, onRock = 0, ore = 0, rock = 0;
		Set<Direction> ways = new HashSet<>();
		for (int x = chunk.getMinBlockX(); x <= chunk.getMaxBlockX(); x++)
			for (int z = chunk.getMinBlockZ(); z <= chunk.getMaxBlockZ(); z++)
				for (int y = lo; y <= hi; y++) {
					BlockState state = level.getBlockState(pos.set(x, y, z));
					int what = geode.at(x, y, z, y, Body.NO_DEPTH);
					if (Rocks.isOre(Mineral.CELESTINE, state))
						ore++;
					else if (what == Body.ROCK)
						rock++;
					boolean crystal = state.is(ModOres.CELESTINE_CLUSTER.get());
					h.assertTrue(what == Body.HOLLOW == (crystal || state.isAir()), "only the hollow should be open, and dry, at "
						+ pos + " is " + state);
					if (!crystal) {
						air += what == Body.HOLLOW ? 1 : 0;
						continue;
					}
					Direction faces = state.getValue(AmethystClusterBlock.FACING);
					ways.add(faces);
					BlockState on = level.getBlockState(pos.relative(faces.getOpposite()));
					h.assertTrue(state.canSurvive(level, pos), "a crystal at " + pos + " should have a wall to stand on, has " + on);
					if (Rocks.isOre(Mineral.CELESTINE, on))
						onOre++;
					else
						onRock++;
				}
		h.assertTrue(onOre > 5 && onOre > onRock && air > 0 && ore > onOre / 2 && rock > 0, "crystals should stand here and "
			+ "there on the walls, most of them on ore: " + onOre + " on " + ore + " ores, " + onRock + " on bare limestone, "
			+ air + " blocks of open hollow");
		h.assertTrue(ways.size() >= 3 && ways.contains(Direction.UP), "they should stand on floor and walls alike: " + ways);
		h.succeed();
	}

	/**
	 * What somebody built is no rock: a body that runs into a structure's piece leaves out all that lies in its box, and
	 * takes the rock beside it as it would. (Desert temples had hematite in their sandstone.)
	 */
	@GameTest(template = GT.PLATFORM, batch = BATCH, timeoutTicks = 400)
	public static void aBodyLeavesWhatSomebodyBuilt(GameTestHelper h) {
		ServerLevel level = h.getLevel();
		Body lens = near(h, Formation.MAGNETITE, -20000, -40000);
		ChunkPos chunk = new ChunkPos(new BlockPos((int) Math.floor(lens.cx), 0, (int) Math.floor(lens.cz)));
		int lo = Math.max((int) lens.cv - 8, -59), hi = Math.min((int) lens.cv + 8, -1);
		fill(level, chunk, lo, hi, (x, y, z) -> Blocks.STONE);
		// a temple under the ground over half of the chunk
		int half = chunk.getMinBlockX() + 8;
		BoundingBox walls = new BoundingBox(chunk.getMinBlockX(), lo, chunk.getMinBlockZ(), half - 1, hi, chunk.getMaxBlockZ());
		Structure temple = level.registryAccess().registryOrThrow(Registries.STRUCTURE).getOrThrow(BuiltinStructures.DESERT_PYRAMID);
		ChunkAccess access = level.getChunk(chunk.x, chunk.z);
		access.setStartForStructure(temple, new StructureStart(temple, chunk, 0, new PiecesContainer(List.of(new Walls(walls)))));
		access.addReferenceForStructure(temple, chunk.toLong());
		h.assertTrue(OreBodies.built(level, chunk).equals(List.of(walls)), "the temple should be known in its chunk");
		h.assertTrue(OreBodies.built(level, new ChunkPos(chunk.x + 1, chunk.z)).isEmpty(), "and not in the next");

		OreBodies.draw(level, chunk);

		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		int spared = 0, taken = 0;
		for (int x = chunk.getMinBlockX(); x <= chunk.getMaxBlockX(); x++)
			for (int z = chunk.getMinBlockZ(); z <= chunk.getMaxBlockZ(); z++)
				for (int y = lo; y <= hi; y++) {
					boolean inLens = lens.at(x, y, z, y, Body.NO_DEPTH) == Body.MAIN;
					BlockState state = level.getBlockState(pos.set(x, y, z));
					if (x < half) {
						h.assertTrue(state.is(Blocks.STONE), "the temple's wall at " + pos + " should be left as it is, is " + state);
						spared += inLens ? 1 : 0;
					} else if (inLens && Rocks.isOre(Mineral.MAGNETITE, state))
						taken++;
				}
		// gone again, so nothing of it is saved with the test world
		access.setStartForStructure(temple, StructureStart.INVALID_START);
		h.assertTrue(spared > 10 && taken > 10, "the lens should run through the temple and the rock beside it: " + spared
			+ " blocks of it in the walls left, " + taken + " beside them ore");
		h.succeed();
	}

	/** A structure's piece that is only the box it fills. */
	private static final class Walls extends StructurePiece {
		Walls(BoundingBox box) {
			super(StructurePieceType.DESERT_PYRAMID_PIECE, 0, box);
		}

		@Override
		protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {}

		@Override
		public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator,
			RandomSource random, BoundingBox box, ChunkPos chunk, BlockPos pivot) {}
	}

	/** The first body of a formation in the test world this far from the tests. */
	private static Body near(GameTestHelper h, Formation formation, int dx, int dz) {
		ServerLevel level = h.getLevel();
		BlockPos far = h.absolutePos(BlockPos.ZERO).offset(dx, 0, dz);
		int cell = formation.spec.cell, i = Math.floorDiv(far.getX(), cell), k = Math.floorDiv(far.getZ(), cell);
		for (int n = 0; n < 64; n++) {
			Body body = OreBodies.body(formation, level, level.getSeed(), i + n, 0, k);
			if (body != null)
				return body;
		}
		throw new IllegalStateException("one of 64 cells should have a body of " + formation);
	}

	private interface Ground {
		Block at(int x, int y, int z);
	}

	private static void fill(ServerLevel level, ChunkPos chunk, int lo, int hi, Ground ground) {
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		for (int x = chunk.getMinBlockX(); x <= chunk.getMaxBlockX(); x++)
			for (int z = chunk.getMinBlockZ(); z <= chunk.getMaxBlockZ(); z++)
				for (int y = lo; y <= hi; y++)
					level.setBlock(pos.set(x, y, z), ground.at(x, y, z).defaultBlockState(), Block.UPDATE_CLIENTS);
	}
}
