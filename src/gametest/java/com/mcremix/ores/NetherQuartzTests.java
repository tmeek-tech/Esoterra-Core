package com.mcremix.ores;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.mcremix.McRemix;
import com.mcremix.flint.FlintTools;
import com.mcremix.gametest.GT;
import com.mcremix.registry.ModOres;
import com.mcremix.registry.ModTags;
import com.simibubi.create.content.processing.recipe.ProcessingRecipe;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * The Nether's quartz veins and crimsite nether quartz ore (0.91.0; Taran, 2026-12-03: "Can you move the nether quartz
 * veins to the Progression Remix mod and add crimsite nether quartz?"): the ore, the veins' noise as Exploration Remix
 * drew it, a chunk's veins cutting netherrack alone with a thin fringe of vanilla's quartz ore round them (Taran's card),
 * and the Nether's biomes drawing the veins in place of vanilla's scattered quartz.
 */
@GameTestHolder(McRemix.ID)
@PrefixGameTestTemplate(false)
public class NetherQuartzTests {
	/**
	 * A batch of their own, which runs after the default batch (batches run in the order of their names' hashes), so
	 * adding these moved no test of the default batch on the test grid. One there cares where it stands:
	 * RuinTests.ruinsAreTheSameAcrossChunks places a house whole and in parts on its platform's most decayed spot, and at
	 * the spot these tests moved it to, a fallen log and the vines over it came out differently across a chunk seam, the
	 * known gap in docs/TEST_REPORT.md (0.38.0).
	 */
	static final String BATCH = "netherQuartzVeins";
	private static final long SEED = 8675309L;
	/** Amplified Nether's rows (min_y 0, height 256), as in Taran's pack. */
	private static final int FLOOR = 0, DEPTH = 256;

	private static Block crimsite() {
		return ForgeRegistries.BLOCKS.getValue(new ResourceLocation("create", "crimsite"));
	}

	/**
	 * Nether quartz is an ore of crimsite alone: any pickaxe mines it for one of vanilla's quartz and experience, Silk
	 * Touch keeps the ore, a bare hand gets nothing; it is quartz ore to other mods and breaks like crimsite, a little
	 * harder; crushed, it gives quartz as Create's crushing of vanilla's nether quartz ore does.
	 */
	@GameTest(template = GT.PLATFORM, batch = BATCH)
	public static void crimsiteNetherQuartzOreIsTheNethersQuartzOre(GameTestHelper h) {
		Block ore = ModOres.ore(Mineral.NETHER_QUARTZ, Host.CRIMSITE);
		h.assertTrue(ore != null && ForgeRegistries.BLOCKS.getKey(ore).equals(McRemix.asResource(
			"crimsite_nether_quartz_ore")), "nether quartz in crimsite should be esoterra_core:crimsite_nether_quartz_ore, is " + ore);
		h.assertTrue(Mineral.NETHER_QUARTZ.hosts.equals(List.of(Host.CRIMSITE)), "nether quartz should sit in crimsite "
			+ "alone, sits in " + Mineral.NETHER_QUARTZ.hosts);
		h.assertTrue(Rocks.ore(Mineral.NETHER_QUARTZ, crimsite().defaultBlockState()) == ore.defaultBlockState(),
			"crimsite should make nether quartz ore of itself");
		h.assertTrue(Rocks.ore(Mineral.NETHER_QUARTZ, Blocks.NETHERRACK.defaultBlockState()) == null,
			"netherrack is no rock of this mod's: vanilla's nether quartz ore is netherrack's");
		BlockState state = ore.defaultBlockState();
		h.assertTrue(state.is(BlockTags.MINEABLE_WITH_PICKAXE) && !state.is(BlockTags.NEEDS_STONE_TOOL)
			&& !state.is(BlockTags.NEEDS_IRON_TOOL), "any pickaxe should mine it");
		h.assertTrue(state.is(net.minecraft.tags.TagKey.create(Registries.BLOCK, new ResourceLocation("forge", "ores/quartz")))
			&& new ItemStack(ore).is(ItemTags.create(new ResourceLocation("forge", "ores/quartz"))),
			"it should be quartz ore to other mods (forge:ores/quartz), block and item");
		float rock = crimsite().defaultBlockState().getDestroySpeed(h.getLevel(), BlockPos.ZERO);
		h.assertTrue(state.getDestroySpeed(h.getLevel(), BlockPos.ZERO) > rock, "it should be a little harder than "
			+ "crimsite (" + rock + "), is " + state.getDestroySpeed(h.getLevel(), BlockPos.ZERO));
		h.assertTrue(state.getMapColor(h.getLevel(), BlockPos.ZERO) == MapColor.COLOR_RED, "it should be red on maps");

		BlockPos pos = new BlockPos(4, 2, 4);
		AABB box = new AABB(h.absolutePos(pos)).inflate(2);
		h.getLevel().getEntitiesOfClass(ExperienceOrb.class, box).forEach(ExperienceOrb::discard);
		h.setBlock(pos, ore);
		List<ItemStack> drops = GT.breakWith(h, pos, FlintTools.PICKAXE.asStack());
		h.assertTrue(drops.size() == 1 && drops.get(0).is(Items.QUARTZ) && drops.get(0).getCount() == 1,
			"a flint pickaxe should get one quartz out of it, got " + drops);
		h.assertTrue(!h.getLevel().getEntitiesOfClass(ExperienceOrb.class, box).isEmpty(),
			"mining it for its quartz should drop experience, as vanilla's nether quartz ore does");
		h.getLevel().getEntitiesOfClass(ExperienceOrb.class, box).forEach(ExperienceOrb::discard);
		ItemStack silk = new ItemStack(Items.IRON_PICKAXE);
		silk.enchant(Enchantments.SILK_TOUCH, 1);
		h.setBlock(pos, ore);
		drops = GT.breakWith(h, pos, silk);
		h.assertTrue(drops.size() == 1 && drops.get(0).is(ore.asItem()), "Silk Touch should keep the ore, got " + drops);
		h.setBlock(pos, ore);
		drops = GT.breakWith(h, pos, ItemStack.EMPTY);
		h.assertTrue(drops.isEmpty(), "a bare hand should get nothing out of it, got " + drops);

		Recipe<?> recipe = h.getLevel().getRecipeManager().byKey(McRemix.asResource("crushing/nether_quartz_ore"))
			.orElse(null);
		h.assertTrue(recipe instanceof ProcessingRecipe<?> crushing && crushing.getIngredients().get(0).test(
			new ItemStack(ore)) && crushing.getRollableResults().get(0).getStack().is(Items.QUARTZ)
			&& crushing.getRollableResults().get(0).getStack().getCount() == 2, "crushed, it should give two quartz, as "
				+ "Create's crushing of vanilla's nether quartz ore does");
		h.succeed();
	}

	/**
	 * Every Nether biome draws the quartz veins, once a chunk with no placement, a step before vanilla's Nether ores, and
	 * none places vanilla's scattered quartz in any step (Amplified Nether's keeps its ids); the Nether's gold and ancient
	 * debris stay, and the overworld has no veins.
	 */
	@GameTest(template = GT.PLATFORM, batch = BATCH)
	public static void theNethersBiomesDrawTheVeinsInPlaceOfScatteredQuartz(GameTestHelper h) {
		var biomes = h.getLevel().registryAccess().registryOrThrow(Registries.BIOME);
		ResourceLocation veins = McRemix.asResource("nether_quartz_veins");
		var placed = h.getLevel().registryAccess().registryOrThrow(Registries.PLACED_FEATURE).get(veins);
		h.assertTrue(placed != null && placed.placement().isEmpty(), "the veins' placed feature should have no placement");
		for (ResourceKey<Biome> key : List.of(Biomes.NETHER_WASTES, Biomes.BASALT_DELTAS, Biomes.SOUL_SAND_VALLEY,
			Biomes.CRIMSON_FOREST, Biomes.WARPED_FOREST)) {
			List<HolderSet<PlacedFeature>> steps = biomes.getOrThrow(key).getGenerationSettings().features();
			HolderSet<PlacedFeature> ores = steps.get(GenerationStep.Decoration.UNDERGROUND_ORES.ordinal());
			h.assertTrue(ores.stream().filter(f -> f.is(veins)).count() == 1, key.location() + " should draw the veins once");
			List<String> left = new ArrayList<>();
			for (HolderSet<PlacedFeature> step : steps)
				for (Holder<PlacedFeature> feature : step)
					for (String old : List.of("minecraft:ore_quartz_nether", "minecraft:ore_quartz_deltas"))
						if (feature.is(new ResourceLocation(old)))
							left.add(old);
			h.assertTrue(left.isEmpty(), key.location() + " should no longer scatter quartz: " + left);
			int gold = -1, debris = -1;
			for (int i = 0; i < steps.size(); i++)
				for (Holder<PlacedFeature> feature : steps.get(i)) {
					if (feature.is(new ResourceLocation("minecraft", "ore_gold_nether"))
						|| feature.is(new ResourceLocation("minecraft", "ore_gold_deltas")))
						gold = i;
					if (feature.is(new ResourceLocation("minecraft", "ore_ancient_debris_large")))
						debris = i;
				}
			h.assertTrue(gold >= 0 && debris >= 0, key.location() + " should keep the Nether's gold and ancient debris");
			h.assertTrue(gold > GenerationStep.Decoration.UNDERGROUND_ORES.ordinal(), key.location() + "'s gold should "
				+ "come a step after the veins, as vanilla lays the Nether's ores at underground_decoration");
		}
		for (ResourceKey<Biome> key : List.of(Biomes.PLAINS, Biomes.DEEP_DARK))
			for (HolderSet<PlacedFeature> step : biomes.getOrThrow(key).getGenerationSettings().features())
				h.assertTrue(step.stream().noneMatch(f -> f.is(veins)), key.location() + " should draw no quartz veins");
		h.succeed();
	}

	/** The veins keep off the Nether's floor and roof, and a chunk hands out its own blocks alone, the same each time. */
	@GameTest(template = GT.PLATFORM, batch = BATCH)
	public static void veinsKeepOffTheFloorAndRoofAndComeOutTheSameEveryTime(GameTestHelper h) {
		NetherQuartzVeins v = new NetherQuartzVeins(SEED, FLOOR, DEPTH);
		h.assertTrue(v.lowest() == FLOOR + NetherQuartzVeins.MARGIN && v.highest() == FLOOR + DEPTH - 1
			- NetherQuartzVeins.MARGIN, "the veins should run from " + (FLOOR + NetherQuartzVeins.MARGIN) + " to "
				+ (FLOOR + DEPTH - 1 - NetherQuartzVeins.MARGIN) + ", run from " + v.lowest() + " to " + v.highest());
		List<long[]> first = new ArrayList<>(), again = new ArrayList<>();
		for (int pass = 0; pass < 2; pass++) {
			List<long[]> into = pass == 0 ? first : again;
			for (int cx = 2; cx < 6; cx++)
				for (int cz = -3; cz < 1; cz++) {
					int ox = cx, oz = cz;
					v.chunk(cx, cz, (x, y, z, part) -> {
						h.assertTrue(x >> 4 == ox && z >> 4 == oz, "chunk " + ox + ", " + oz + " handed out " + x + ", " + z);
						h.assertTrue(y >= v.lowest() && y <= v.highest(), "a vein block at row " + y);
						into.add(new long[] { x, y, z, part.ordinal() });
					});
				}
		}
		h.assertTrue(!first.isEmpty() && first.size() == again.size(), "the same chunks should hand out the same "
			+ "number of vein blocks, " + first.size() + " and " + again.size());
		for (int i = 0; i < first.size(); i++)
			h.assertTrue(Arrays.equals(first.get(i), again.get(i)), "vein block " + i + " should come out the same");
		// a stretch of columns asked for alone, inside a chunk or across chunks, gives the chunk's own blocks there in
		// the same order (the fringe reads the columns over a chunk's border this way)
		for (int cx = 2; cx < 6; cx++)
			for (int cz = -3; cz < 1; cz++) {
				int x0 = cx << 4, z0 = cz << 4, ocx = cx, ocz = cz;
				List<long[]> own = new ArrayList<>(), wide = new ArrayList<>(), narrow = new ArrayList<>();
				v.chunk(cx, cz, (x, y, z, part) -> own.add(new long[] { x, y, z, part.ordinal() }));
				v.region(x0 - 11, z0 - 13, x0 + 22, z0 + 23, (x, y, z, part) -> {
					if (x >> 4 == ocx && z >> 4 == ocz)
						wide.add(new long[] { x, y, z, part.ordinal() });
				});
				v.region(x0 + 2, z0 + 3, x0 + 10, z0 + 12, (x, y, z, part) -> narrow.add(new long[] { x, y, z,
					part.ordinal() }));
				h.assertTrue(same(own, wide), "a stretch across chunks should give chunk " + cx + ", " + cz + "'s blocks");
				h.assertTrue(same(own.stream().filter(b -> b[0] >= x0 + 2 && b[0] <= x0 + 10 && b[2] >= z0 + 3
					&& b[2] <= z0 + 12).toList(), narrow), "a stretch inside chunk " + cx + ", " + cz + " should give its "
						+ "blocks there");
			}
		h.succeed();
	}

	private static boolean same(List<long[]> a, List<long[]> b) {
		if (a.size() != b.size())
			return false;
		for (int i = 0; i < a.size(); i++)
			if (!Arrays.equals(a.get(i), b.get(i)))
				return false;
		return true;
	}

	/**
	 * The veins come out block for block as Exploration Remix drew them (its 0.36.1), so a Nether made before the move
	 * goes on with the same veins where new chunks meet old ones: the 256 chunks round the world's middle, for the
	 * Amplified Nether's 256 rows and the plain Nether's 128, give Exploration Remix's counts and order of blocks.
	 */
	@GameTest(template = GT.PLATFORM, batch = BATCH, timeoutTicks = 400)
	public static void veinsComeOutAsExplorationRemixDrewThem(GameTestHelper h) {
		// floor, depth, then Exploration Remix 0.36.1's rock, quartz and quartz blocks, and the hash of the blocks in order
		long[][] drawn = { { 0, 256, 150752, 35856, 0, -1113435972061460882L },
			{ 0, 128, 112002, 29797, 0, -5717221930927653171L } };
		for (long[] want : drawn) {
			NetherQuartzVeins v = new NetherQuartzVeins(SEED, (int) want[0], (int) want[1]);
			long[] n = new long[NetherQuartzVeins.Part.values().length];
			long[] hash = { 17 };
			for (int cx = -8; cx < 8; cx++)
				for (int cz = -8; cz < 8; cz++)
					v.chunk(cx, cz, (x, y, z, part) -> {
						n[part.ordinal()]++;
						hash[0] = hash[0] * 1000003L + (x * 73856093L ^ y * 19349663L ^ z * 83492791L) * 7 + part.ordinal();
					});
			h.assertTrue(n[0] == want[2] && n[1] == want[3] && n[2] == want[4] && hash[0] == want[5], "a Nether of "
				+ want[1] + " rows should draw Exploration Remix's veins: " + want[2] + " rock, " + want[3] + " quartz, "
				+ want[4] + " blocks and hash " + want[5] + ", draws " + n[0] + ", " + n[1] + ", " + n[2] + " and " + hash[0]);
		}
		h.succeed();
	}

	/**
	 * A vein is about a percent of the rows it runs in (half as thick again as vanilla's veins, Taran's card), a tenth of
	 * it quartz at a stretch's edge up to three tenths deep in it (the card: as vanilla's veins), with no quartz blocks
	 * (the card: none).
	 */
	@GameTest(template = GT.PLATFORM, batch = BATCH, timeoutTicks = 200)
	public static void aVeinIsAboutAPercentOfTheRowsAndATenthToAThirdQuartz(GameTestHelper h) {
		NetherQuartzVeins v = new NetherQuartzVeins(SEED, FLOOR, DEPTH);
		long[] n = new long[NetherQuartzVeins.Part.values().length];
		for (int cx = -8; cx < 8; cx++)
			for (int cz = -8; cz < 8; cz++)
				v.chunk(cx, cz, (x, y, z, part) -> n[part.ordinal()]++);
		long vein = n[0] + n[1] + n[2];
		double share = vein / (256.0 * 256.0 * (v.highest() - v.lowest() + 1));
		h.assertTrue(share > 0.006 && share < 0.025, "the veins should fill about a percent of their rows, fill " + share);
		double ore = n[NetherQuartzVeins.Part.ORE.ordinal()] / (double) vein;
		h.assertTrue(ore > 0.08 && ore < 0.3, "a tenth to a third of a vein should be quartz, is " + ore);
		h.assertTrue(n[NetherQuartzVeins.Part.BLOCK.ordinal()] == 0 && NetherQuartzVeins.BLOCK_CHANCE == 0
			&& NetherQuartzVeins.RIBBON == 0.12, "no quartz blocks, and ribbons half as thick again as vanilla's");
		int fringe = 0;
		for (int x = 0; x < 64; x++)
			for (int y = 0; y < 64; y++)
				for (int z = 0; z < 64; z++)
					if (v.inFringe(x, y, z))
						fringe++;
		double fringeShare = fringe / (64.0 * 64.0 * 64.0);
		h.assertTrue(fringeShare > 0.06 && fringeShare < 0.074, "about one block in fifteen of the netherrack touching a "
			+ "vein should be vanilla's quartz ore (Taran's card), is " + fringeShare);
		h.succeed();
	}

	/**
	 * Drawing a chunk's veins far from the tests cuts netherrack alone: its netherrack becomes crimsite or nether quartz
	 * in crimsite exactly where the noise puts a vein's rock or ore, the basalt, blackstone, soul sand and glass through it
	 * stay as they are, and the netherrack touching a vein block laid, face to face, is vanilla's nether quartz ore
	 * exactly where the fringe falls (Taran's card: "A thin fringe of it"), a vein just over the chunk's border counting
	 * where the chunk beside it holds netherrack. Nothing over the border changes.
	 */
	@GameTest(template = GT.PLATFORM, batch = BATCH, timeoutTicks = 400)
	public static void drawingAChunksVeinsCutsNetherrackAloneWithAFringe(GameTestHelper h) {
		ServerLevel level = h.getLevel();
		int y0 = h.absolutePos(BlockPos.ZERO).getY() + 8, y1 = y0 + 23;
		// rows of a Nether set round the box, the box well inside the veins' rows
		NetherQuartzVeins v = new NetherQuartzVeins(level.getSeed(), y0 - 48, 256);
		Block crimsite = crimsite(), ore = ModOres.ore(Mineral.NETHER_QUARTZ, Host.CRIMSITE);
		ChunkPos far = new ChunkPos(h.absolutePos(BlockPos.ZERO).offset(-20000, 0, -20000));
		ChunkPos chunk = null;
		Map<Long, NetherQuartzVeins.Part> parts = null;
		// rock, quartz, other blocks a vein crosses, fringe, and fringe touching vein over the border alone
		int[] want = null;
		for (int i = 0; i < 256 && chunk == null; i++) {
			ChunkPos at = new ChunkPos(far.x + i % 16, far.z + i / 16);
			Map<Long, NetherQuartzVeins.Part> p = veins(v, at, y0, y1);
			int[] n = new int[5];
			for (int x = at.getMinBlockX(); x <= at.getMaxBlockX(); x++)
				for (int z = at.getMinBlockZ(); z <= at.getMaxBlockZ(); z++)
					for (int y = y0; y <= y1; y++) {
						Block after = after(v, p, at, x, y, z, y0, y1, crimsite, ore);
						if (after == crimsite)
							n[0]++;
						else if (after == ore)
							n[1]++;
						else if (after == Blocks.NETHER_QUARTZ_ORE) {
							n[3]++;
							if (!touches(p, at, x, y, z, y0, y1, true))
								n[4]++;
						} else if (p.containsKey(BlockPos.asLong(x, y, z)))
							n[2]++;
					}
			if (n[0] > 40 && n[1] > 4 && n[2] > 0 && n[3] > 2 && n[4] > 0) {
				chunk = at;
				parts = p;
				want = n;
			}
		}
		h.assertTrue(chunk != null, "one of 256 chunks should hold a stretch of vein in the box's rows, with a fringe some "
			+ "of which touches vein over the chunk's border alone");
		int x0 = chunk.getMinBlockX(), z0 = chunk.getMinBlockZ();
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		// the box, the row of columns round it in the chunks beside it, and basalt above and below
		for (int x = x0 - 1; x <= x0 + 16; x++)
			for (int z = z0 - 1; z <= z0 + 16; z++)
				for (int y = y0 - 1; y <= y1 + 1; y++)
					level.setBlock(pos.set(x, y, z), (y < y0 || y > y1 ? Blocks.BASALT : other(x, y, z))
						.defaultBlockState(), Block.UPDATE_CLIENTS);
		int set = v.draw(level.getChunk(chunk.x, chunk.z), level);

		int[] found = new int[3];
		for (int x = x0 - 1; x <= x0 + 16; x++)
			for (int z = z0 - 1; z <= z0 + 16; z++)
				for (int y = y0 - 1; y <= y1 + 1; y++) {
					BlockState state = level.getBlockState(pos.set(x, y, z));
					boolean box = x >= x0 && x < x0 + 16 && z >= z0 && z < z0 + 16 && y >= y0 && y <= y1;
					Block was = y < y0 || y > y1 ? Blocks.BASALT : other(x, y, z);
					Block should = box ? after(v, parts, chunk, x, y, z, y0, y1, crimsite, ore) : was;
					h.assertTrue(state.is(should), (box ? "" : "over the chunk's border or the box's rows, ") + was
						+ " at " + pos + " should be " + should + ", is " + state);
					if (box && should != was)
						found[should == crimsite ? 0 : should == ore ? 1 : 2]++;
				}
		h.assertTrue(found[0] == want[0] && found[1] == want[1] && found[2] == want[3], "the vein should have laid "
			+ want[0] + " crimsite, " + want[1] + " quartz and a fringe of " + want[3] + " (" + want[4] + " touching vein "
				+ "over the border alone), laid " + found[0] + ", " + found[1] + " and " + found[2]);
		h.assertTrue(set == found[0] + found[1] + found[2], "the draw should count what it set: " + set + ", found "
			+ (found[0] + found[1] + found[2]));
		h.assertTrue(Blocks.NETHERRACK.defaultBlockState().is(ModTags.Blocks.NETHER_QUARTZ_VEIN_HOST)
			&& !Blocks.BASALT.defaultBlockState().is(ModTags.Blocks.NETHER_QUARTZ_VEIN_HOST),
			"the veins should cut netherrack alone");
		h.succeed();
	}

	/** The vein blocks of the chunk and the row of columns round it, in the box's rows and one more below and above. */
	private static Map<Long, NetherQuartzVeins.Part> veins(NetherQuartzVeins v, ChunkPos chunk, int y0, int y1) {
		Map<Long, NetherQuartzVeins.Part> parts = new HashMap<>();
		v.region(chunk.getMinBlockX() - 1, chunk.getMinBlockZ() - 1, chunk.getMaxBlockX() + 1, chunk.getMaxBlockZ() + 1,
			(x, y, z, part) -> {
				if (y >= y0 - 1 && y <= y1 + 1)
					parts.put(BlockPos.asLong(x, y, z), part);
			});
		return parts;
	}

	/** What the box's block at (x, y, z), in the chunk, should be once the chunk's veins are drawn. */
	private static Block after(NetherQuartzVeins v, Map<Long, NetherQuartzVeins.Part> parts, ChunkPos chunk, int x, int y,
		int z, int y0, int y1, Block crimsite, Block ore) {
		Block was = other(x, y, z);
		if (was != Blocks.NETHERRACK)
			return was;
		NetherQuartzVeins.Part part = parts.get(BlockPos.asLong(x, y, z));
		if (part != null)
			return part == NetherQuartzVeins.Part.FILLER ? crimsite : ore;
		return v.inFringe(x, y, z) && touches(parts, chunk, x, y, z, y0, y1, false) ? Blocks.NETHER_QUARTZ_ORE
			: Blocks.NETHERRACK;
	}

	/**
	 * Whether the block at (x, y, z) touches a vein block laid, face to face: netherrack in the box's rows where the noise
	 * puts a vein, in the chunk or (unless {@code inChunk}) just over its border.
	 */
	private static boolean touches(Map<Long, NetherQuartzVeins.Part> parts, ChunkPos chunk, int x, int y, int z, int y0,
		int y1, boolean inChunk) {
		for (Direction d : Direction.values()) {
			int nx = x + d.getStepX(), ny = y + d.getStepY(), nz = z + d.getStepZ();
			if (inChunk && (nx >> 4 != chunk.x || nz >> 4 != chunk.z))
				continue;
			if (ny >= y0 && ny <= y1 && other(nx, ny, nz) == Blocks.NETHERRACK
				&& parts.containsKey(BlockPos.asLong(nx, ny, nz)))
				return true;
		}
		return false;
	}

	/** The box's blocks: netherrack mostly, with the Nether's other ground and glass all through it. */
	private static Block other(int x, int y, int z) {
		if (Math.floorMod(x + y + z, 7) == 0)
			return Blocks.BASALT;
		if (Math.floorMod(x - 2 * y + z, 11) == 0)
			return Blocks.BLACKSTONE;
		if (Math.floorMod(2 * x + y - z, 13) == 0)
			return Blocks.SOUL_SAND;
		if (Math.floorMod(x + 3 * z - y, 17) == 0)
			return Blocks.GLASS;
		return Blocks.NETHERRACK;
	}
}
