package com.mcremix.ores;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import com.mcremix.McRemix;
import com.mcremix.compat.Leftovers;
import com.mcremix.crucible.CrucibleRecipes;
import com.mcremix.crucible.MeltingRecipe;
import com.mcremix.flint.FlintTools;
import com.mcremix.fluids.Chemical;
import com.mcremix.fluids.MoltenMetal;
import com.mcremix.gametest.GT;
import com.mcremix.heat.HeatLevel;
import com.mcremix.kiln.KilnProcessing;
import com.mcremix.ores.Formation.Mode;
import com.mcremix.ores.Formation.Shape;
import com.mcremix.ores.Formation.Spec;
import com.mcremix.registry.ModBlocks;
import com.mcremix.registry.ModDyes;
import com.mcremix.registry.ModItems;
import com.mcremix.registry.ModEarths;
import com.mcremix.registry.ModOldMetals;
import com.mcremix.registry.ModOres;
import com.mcremix.registry.ModOven;
import com.mcremix.registry.ModRareEarths;
import com.mcremix.registry.ModRefinery;
import com.mcremix.registry.ModSilicon;
import com.mcremix.registry.ModUv;
import com.simibubi.create.AllItems;
import com.simibubi.create.AllRecipeTypes;
import com.simibubi.create.content.processing.recipe.ProcessingRecipe;
import com.simibubi.create.content.processing.sequenced.SequencedAssemblyRecipe;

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
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.RandomSource;
import net.minecraft.util.valueproviders.ConstantInt;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DropExperienceBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkStatus;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.blockpredicates.BlockPredicate;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.DiskConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.OreConfiguration;
import net.minecraft.world.level.levelgen.feature.stateproviders.RuleBasedBlockStateProvider;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.level.levelgen.structure.templatesystem.BlockMatchTest;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Realistic ores (0.42.0): an ore block for each mineral in each rock it occurs in, the tools each takes, the ore bodies'
 * plans, the vanilla ores turned into real minerals, the bodies in the overworld's worldgen, and each mineral's own way
 * to its metal. Since 0.44.0, coal seams, lapis in marble and diamonds in kimberlite pipes too.
 */
@GameTestHolder(McRemix.ID)
@PrefixGameTestTemplate(false)
public class OreTests {
	private static ResourceLocation id(BlockState state) {
		return ForgeRegistries.BLOCKS.getKey(state.getBlock());
	}

	/** Every mineral has an ore in each rock it occurs in, and leaves every other block as it is. */
	@GameTest(template = GT.PLATFORM)
	public static void everyMineralHasAnOreInEachOfItsRocks(GameTestHelper h) {
		int ores = 0;
		for (Mineral mineral : Mineral.values())
			for (Host host : Host.values()) {
				Block rock = ForgeRegistries.BLOCKS.getValue(host.block);
				h.assertTrue(rock != null && rock != Blocks.AIR, host + "'s rock " + host.block + " should be registered");
				h.assertTrue(Rocks.host(rock.defaultBlockState()) == host, rock + " should be known as " + host);
				BlockState ore = Rocks.ore(mineral, rock.defaultBlockState());
				if (!mineral.occursIn(host)) {
					h.assertTrue(ore == null, mineral + " should leave " + host + " as it is, makes " + ore);
					continue;
				}
				ores++;
				h.assertTrue(ore != null && id(ore).equals(McRemix.asResource(mineral.blockId(host))),
					mineral + " in " + host + " should be " + mineral.blockId(host) + ", is " + ore);
				h.assertTrue(Rocks.host(ore) == null, "no ore should sit in another ore: " + ore);
				h.assertTrue(ore.getSoundType() == rock.defaultBlockState().getSoundType() || host.like.get() != rock,
					ore + " should sound like " + rock);
			}
		int registered = 0;
		for (Block block : ForgeRegistries.BLOCKS.getValues()) {
			ResourceLocation key = ForgeRegistries.BLOCKS.getKey(block);
			if (key.getNamespace().equals(McRemix.ID) && key.getPath().endsWith("_ore")
				&& !key.getPath().equals("bauxite_ore"))
				registered++;
		}
		h.assertTrue(registered == ores, "there should be one ore block for each mineral in each of its rocks (" + ores
			+ "), there are " + registered);

		BlockState basalt = Blocks.BASALT.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X);
		BlockState ore = Rocks.ore(Mineral.NATIVE_COPPER, basalt);
		h.assertTrue(ore != null && ore.getValue(RotatedPillarBlock.AXIS) == Direction.Axis.X,
			"native copper in basalt lying on its side should lie the same way, is " + ore);
		for (BlockState not : List.of(Blocks.AIR.defaultBlockState(), Blocks.WATER.defaultBlockState(),
			Blocks.COBBLESTONE.defaultBlockState(), Blocks.STONE_BRICKS.defaultBlockState(),
			ModOres.ore(Mineral.HEMATITE, Host.STONE).defaultBlockState()))
			h.assertTrue(Rocks.ore(Mineral.HEMATITE, not) == null, "hematite should never replace " + not);

		// the layers Esoterra: Depths paints round its caves under deserts and badlands (its block tag painted_rock): a coal
		// seam runs through all of them, not broken off at each colour
		for (Block layer : List.of(Blocks.SMOOTH_SANDSTONE, Blocks.SANDSTONE, Blocks.SMOOTH_RED_SANDSTONE,
			Blocks.RED_SANDSTONE, Blocks.WHITE_TERRACOTTA, Blocks.ORANGE_TERRACOTTA, Blocks.TERRACOTTA,
			Blocks.PINK_TERRACOTTA, Blocks.MAGENTA_TERRACOTTA, Blocks.LIGHT_BLUE_TERRACOTTA,
			ForgeRegistries.BLOCKS.getValue(Host.OCHRUM.block)))
			h.assertTrue(Rocks.ore(Mineral.COAL, layer.defaultBlockState()) != null, "coal should lie in " + layer);
		h.succeed();
	}

	/**
	 * Some of the crust round deep lava is cinnabar (0.121.0): about one crust block in ten, in patches of its own, so
	 * the block beside a cinnabar block is cinnabar far more often than chance.
	 */
	@GameTest(template = GT.PLATFORM)
	public static void cinnabarCrustsInPatches(GameTestHelper h) {
		long seed = 0x5EEDL;
		int all = 0, cinnabar = 0, both = 0;
		for (int x = 0; x < 64; x++)
			for (int y = -64; y < 0; y++)
				for (int z = 0; z < 64; z++) {
					all++;
					if (!OreBodies.cinnabar(seed, x, y, z))
						continue;
					cinnabar++;
					if (OreBodies.cinnabar(seed, x + 1, y, z))
						both++;
				}
		double share = cinnabar / (double) all, beside = both / (double) Math.max(1, cinnabar);
		h.assertTrue(share > .05 && share < .15, "about one crust block in ten should be cinnabar, " + share + " are");
		h.assertTrue(beside > 3 * share, "cinnabar should come in patches: beside one, " + beside + " are cinnabar");
		h.succeed();
	}

	/**
	 * A flint pickaxe mines most ores, gold quartz and calaverite want iron, bog iron, heavy sand and borax a shovel, and
	 * Silk Touch keeps the ore. Each drops its own mineral and nothing else ({@link SourceTests}).
	 */
	@GameTest(template = GT.PLATFORM)
	public static void eachOreTakesItsTool(GameTestHelper h) {
		BlockPos pos = new BlockPos(4, 2, 4);
		ItemStack flint = FlintTools.PICKAXE.asStack();
		record Dig(Block ore, ItemStack tool, Item drop, int min, int max) {}
		ItemStack silk = new ItemStack(Items.IRON_PICKAXE);
		silk.enchant(Enchantments.SILK_TOUCH, 1);
		Block chalcopyrite = ModOres.ore(Mineral.CHALCOPYRITE, Host.TUFF);
		for (Dig dig : List.of(new Dig(ModOres.ore(Mineral.HEMATITE, Host.GRANITE), flint, ModOres.HEMATITE.get(), 1, 1),
			new Dig(ModOres.ore(Mineral.MAGNETITE, Host.DEEPSLATE), flint, ModOres.MAGNETITE.get(), 1, 1),
			new Dig(ModOres.ore(Mineral.SPHALERITE, Host.LIMESTONE), flint, ModOres.SPHALERITE.get(), 1, 1),
			new Dig(ModOres.ore(Mineral.GOLD_QUARTZ, Host.STONE), flint, null, 0, 0),
			new Dig(ModOres.ore(Mineral.GOLD_QUARTZ, Host.DEEPSLATE), new ItemStack(Items.IRON_PICKAXE),
				ModOres.GOLD_QUARTZ.get(), 1, 1),
			new Dig(ModOres.ore(Mineral.BOG_IRON, Host.MUD), FlintTools.SHOVEL.asStack(), ModOres.BOG_IRON.get(), 1, 1),
			new Dig(ModOres.ore(Mineral.SULFUR, Host.BASALT), flint, ModDyes.SULFUR.get(), 1, 2),
			new Dig(ModOres.ore(Mineral.CINNABAR, Host.BASALT), flint, ModOldMetals.CINNABAR.get(), 1, 2),
			new Dig(ModOres.ROCK_SALT.get(), flint, ModItems.SALT.get(), 2, 4),
			new Dig(ModOres.BAUXITE_ORE.get(), flint, ModItems.BAUXITE.get(), 1, 2),
			new Dig(chalcopyrite, silk, chalcopyrite.asItem(), 1, 1),
			new Dig(ModOres.ore(Mineral.COAL, Host.SANDSTONE), flint, Items.COAL, 1, 1),
			new Dig(ModOres.ore(Mineral.LAPIS, Host.CALCITE), flint, Items.LAPIS_LAZULI, 4, 9),
			new Dig(ModOres.ore(Mineral.DIAMOND, Host.KIMBERLITE), flint, null, 0, 0),
			new Dig(ModOres.ore(Mineral.DIAMOND, Host.KIMBERLITE), new ItemStack(Items.IRON_PICKAXE), Items.DIAMOND, 1,
				1),
			new Dig(ModOres.KIMBERLITE.get(), flint, ModOres.KIMBERLITE.get().asItem(), 1, 1),
			new Dig(ModOres.ore(Mineral.WILLEMITE, Host.CALCITE), flint, ModUv.WILLEMITE.get(), 1, 1),
			new Dig(ModOres.ore(Mineral.FLUORITE, Host.LIMESTONE), flint, ModSilicon.FLUORITE.get(), 1, 1),
			new Dig(ModOres.ore(Mineral.BARITE, Host.RED_SANDSTONE), flint, ModEarths.BARITE.get(), 1, 1),
			new Dig(ModOres.ore(Mineral.HEAVY_SAND, Host.SAND), FlintTools.SHOVEL.asStack(),
				ModRareEarths.HEAVY_SAND.get(), 1, 1),
			new Dig(ModOres.ore(Mineral.BORAX, Host.CLAY), FlintTools.SHOVEL.asStack(), ModSilicon.BORAX.get(), 1, 2),
			new Dig(ModOres.ore(Mineral.SYLVITE, Host.ROCK_SALT), flint, ModEarths.SYLVITE.get(), 1, 2),
			new Dig(ModOres.ore(Mineral.CALAVERITE, Host.TUFF), flint, null, 0, 0),
			new Dig(ModOres.ore(Mineral.CALAVERITE, Host.TUFF), new ItemStack(Items.IRON_PICKAXE),
				ModRefinery.CALAVERITE.get(), 1, 1))) {
			h.setBlock(pos, dig.ore());
			List<ItemStack> drops = GT.breakWith(h, pos, dig.tool().copy());
			String what = dig.ore() + " mined with " + dig.tool();
			if (dig.drop() == null) {
				h.assertTrue(drops.isEmpty(), what + " should drop nothing, drops " + drops);
				continue;
			}
			h.assertTrue(drops.size() == 1 && drops.get(0).is(dig.drop()) && drops.get(0).getCount() >= dig.min()
				&& drops.get(0).getCount() <= dig.max(), what + " should drop " + dig.min() + " to " + dig.max() + " "
					+ dig.drop() + ", drops " + drops);
		}
		// coal, lapis, diamond and (0.91.0) nether quartz ores give experience, as vanilla's do; the metals' do not
		for (Mineral mineral : Mineral.values())
			for (Host host : mineral.hosts)
				h.assertTrue((ModOres.ore(mineral, host) instanceof DropExperienceBlock) == (mineral == Mineral.COAL
					|| mineral == Mineral.LAPIS || mineral == Mineral.DIAMOND || mineral == Mineral.NETHER_QUARTZ),
					mineral + " in " + host
					+ (mineral.xpMax() > 0 ? " should" : " should not") + " give experience");
		AABB box = new AABB(h.absolutePos(pos)).inflate(2);
		h.getLevel().getEntitiesOfClass(ExperienceOrb.class, box).forEach(ExperienceOrb::discard);
		h.setBlock(pos, ModOres.ore(Mineral.DIAMOND, Host.KIMBERLITE));
		GT.breakWith(h, pos, new ItemStack(Items.IRON_PICKAXE));
		h.assertTrue(!h.getLevel().getEntitiesOfClass(ExperienceOrb.class, box).isEmpty(),
			"mining a diamond ore should drop experience");
		h.succeed();
	}

	/**
	 * Every formation's bodies are planned the same way every time, and nothing of a body lies outside its bounds, or
	 * further from its centre than a chunk looks for it.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 400)
	public static void oreBodiesStayInsideTheirPlans(GameTestHelper h) {
		long seed = 0x5EED0F0AEL;
		Body.Climate anywhere = (x, z) -> true;
		for (Formation formation : Formation.values()) {
			Spec s = formation.spec;
			int bodies = 0, ores = 0, caps = 0, halos = 0, mains = 0;
			for (int i = -20; i < 40 && bodies < 2; i++)
				for (int j = 0; j < s.stack && bodies < 2; j++) {
					Body body = Body.plan(formation, seed, i, j, 7, anywhere);
					if (body == null)
						continue;
					bodies++;
					Body again = Body.plan(formation, seed, i, j, 7, anywhere);
					h.assertTrue(again != null && again.cx == body.cx && again.cv == body.cv && again.cz == body.cz
						&& again.a == body.a && again.b == body.b && again.c == body.c && again.cos == body.cos
						&& again.tanDip == body.tanDip && again.minX == body.minX && again.maxV == body.maxV,
						formation + " should plan the same body every time");
					h.assertTrue(body.cx >= i * s.cell && body.cx < (i + 1) * s.cell && body.cz >= 7 * s.cell
						&& body.cz < 8 * s.cell, formation + "'s body should be centred in its own cell");
					boolean byDepth = s.mode == Mode.DEPTH;
					int step = Math.max(1, (body.maxX - body.minX) / 48);
					for (int x = body.minX - 3; x <= body.maxX + 3; x += step)
						for (int z = body.minZ - 3; z <= body.maxZ + 3; z += step)
							for (int v = body.minV - 3; v <= body.maxV + 3; v++) {
								int y = byDepth ? 60 - v : v;
								int depth = byDepth ? v : s.cap != null ? 60 : Body.NO_DEPTH;
								int what = body.at(x, y, z, v, depth);
								if (what == Body.NONE)
									continue;
								ores++;
								if (what == Body.HALO)
									halos++;
								if (what == Body.MAIN)
									mains++;
								String where = formation + " at " + x + ", " + v + ", " + z;
								h.assertTrue(x >= body.minX && x <= body.maxX && z >= body.minZ && z <= body.maxZ
									&& v >= body.minV && v <= body.maxV, where + " is outside its bounds");
								h.assertTrue(body.reaches(x, z), where + " is in a column it says it never reaches");
								h.assertTrue(Math.abs(x + 0.5 - body.cx) <= formation.reach
									&& Math.abs(z + 0.5 - body.cz) <= formation.reach,
									where + " is further from its centre than a chunk looks");
								h.assertTrue(what == Body.MAIN || (what == Body.ACCESSORY && s.accessory != null)
									|| (what == Body.HALO && s.halo != null) || (what == Body.ROCK && s.matrix != null)
									|| (what == Body.UNDERCLAY && s.underclay) || (what == Body.CORE && s.core != null)
									|| (what == Body.TRACE && s.trace != null)
									|| (what == Body.HOLLOW && s.shape == Shape.GEODE), where + " is " + what);
								if (s.cap != null && !byDepth) {
									h.assertTrue(body.at(x, y, z, v, 2) == Body.NONE,
										where + " should be leached bare just under the ground");
									int near = body.at(x, y, z, v, 8);
									h.assertTrue(near == Body.NONE || near == Body.CAP,
										where + " should be weathered into its cap near the ground, is " + near);
									if (near == Body.CAP)
										caps++;
								}
							}
				}
			h.assertTrue(bodies == 2, formation + " should have bodies in some of 60 cells, found " + bodies);
			h.assertTrue(ores > 0 && mains > 0, formation + "'s bodies should hold some ore");
			h.assertTrue(s.cap == null || caps > 0, formation + " should have a weathered cap");
			h.assertTrue(s.halo == null || halos > 0, formation + " should have a ring of " + s.halo);
		}
		h.succeed();
	}

	/**
	 * A body set by depth never comes up into the ground's top block (Taran's card: no hints; the beaches' ilmenite sand,
	 * which lay on it, is gone since Taran's ask of 2026-11-30): shallow copper oxide lenses, whose shapes reach the top,
	 * are drawn from a block down.
	 */
	@GameTest(template = GT.PLATFORM)
	public static void bodiesSetByDepthStayUnderTheGround(GameTestHelper h) {
		long seed = 0x5EED0F0AEL;
		Body.Climate anywhere = (x, z) -> true;
		int reachingTop = 0;
		for (Formation formation : Formation.values()) {
			if (formation.spec.mode != Mode.DEPTH)
				continue;
			for (int i = -40; i < 40; i++) {
				Body body = Body.plan(formation, seed, i, 0, 3, anywhere);
				if (body == null)
					continue;
				int shallowest = OreBodies.shallowest(body);
				h.assertTrue(shallowest >= 1, formation + " should stay under the ground's top block, not reach "
					+ shallowest);
				if (body.minV <= 0)
					reachingTop++;
			}
		}
		h.assertTrue(reachingTop > 0, "some shallow bodies' shapes should reach the top block, which is kept bare");
		h.succeed();
	}

	/**
	 * Under flat ground every body stops at least a block down (Taran's card: no hints), and a kimberlite pipe four, though
	 * some of their shapes would reach higher (until 0.163.0 those that did not ask for it, iron, zinc and gold, could lie
	 * open where the ground is bare rock). On a hillside, which cuts through a body, all but the pipes reach its face.
	 */
	@GameTest(template = GT.PLATFORM)
	public static void bodiesThatStopUnderTheGroundDo(GameTestHelper h) {
		long seed = 0x5EED0F0AEL;
		Body.Climate anywhere = (x, z) -> true;
		int ground = 20, clipped = 0;
		h.assertTrue(Formation.KIMBERLITE.spec.below == 4 && Formation.COAL.spec.below == 1
			&& Formation.LAPIS.spec.below == 1, "pipes should stop 4 blocks under the ground, seams and lenses 1");
		h.assertTrue(Formation.TIN_LODES.spec.below == 1 && Formation.LEAD_ZINC.spec.below == 1
			&& Formation.GALENA_VEINS.spec.below == 1, "tin lodes, lead-zinc pods and galena veins should stop 1 under it");
		for (Formation formation : Formation.values()) {
			Spec s = formation.spec;
			if (s.mode != Mode.HEIGHT)
				continue;
			for (int i = -40; i < 40; i++)
				for (int j = 0; j < s.stack; j++) {
					Body body = Body.plan(formation, seed, i, j, 3, anywhere);
					if (body == null)
						continue;
					int under = Math.max(1, s.below), top = Math.min(body.maxV, s.ceiling);
					int highest = OreBodies.highest(body, ground, false);
					h.assertTrue(highest == Math.min(top, ground - under), formation + " should stop " + under
						+ " blocks under flat ground, reaches " + highest + " under " + ground);
					h.assertTrue(OreBodies.highest(body, ground, true) == Math.min(top, under == 1 ? ground : ground - under),
						formation + " should " + (under == 1 ? "" : "not ") + "reach a hillside's face");
					if (top > ground - under)
						clipped++;
				}
		}
		h.assertTrue(clipped > 0, "some pipes, seams or lenses should reach higher than they are drawn");
		h.succeed();
	}

	/**
	 * Coal seams fray (0.92.0, Taran: "Make thin coal seams so that the veins don't end abruptly"): past a seam's edge it
	 * runs on a block thick, in patches that thin out the further out they are, where before 0.92.0 it stopped at its
	 * edge, as other seams still do.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 400)
	public static void coalSeamsThinOutPastTheirEdge(GameTestHelper h) {
		long seed = 0x5EED0F0AEL;
		Body.Climate anywhere = (x, z) -> true;
		h.assertTrue(Formation.NATIVE_COPPER.spec.fray == 0 && Formation.ILMENITE.spec.fray == 0,
			"only coal's seams should fray");
		for (Formation formation : List.of(Formation.COAL, Formation.COAL_DEEP)) {
			Spec s = formation.spec;
			h.assertTrue(s.fray > 0, formation + " should fray");
			// past this a block is out in the fray, however far its own edge comes; the fray gives out by its end
			double edge = Math.sqrt(1 + s.rough), end = edge * (1 + s.fray), middle = (edge + end) / 2;
			int bodies = 0;
			for (int i = 0; i < 40 && bodies < 2; i++) {
				Body body = Body.plan(formation, seed, i, 0, 3, anywhere);
				if (body == null)
					continue;
				bodies++;
				int[] columns = new int[2], coal = new int[2];
				for (int x = body.minX; x <= body.maxX; x++)
					for (int z = body.minZ; z <= body.maxZ; z++) {
						double dx = x + 0.5 - body.cx, dz = z + 0.5 - body.cz;
						double u = (dx * body.cos + dz * body.sin) / body.a, w = (-dx * body.sin + dz * body.cos) / body.c;
						double r = Math.sqrt(u * u + w * w);
						if (r <= edge || r >= end)
							continue;
						int half = r < middle ? 0 : 1;
						columns[half]++;
						boolean any = false, last = false;
						for (int v = body.minV; v <= body.maxV; v++) {
							// the coal itself: the fire clay under it is another block (fireClayLiesUnderEveryCoalSeam)
							boolean here = body.at(x, v, z, v, Body.NO_DEPTH) == Body.MAIN;
							h.assertFalse(here && last, formation + " at " + x + ", " + v + ", " + z
								+ " should be a block thick out past its edge");
							any |= here;
							last = here;
						}
						if (any)
							coal[half]++;
					}
				double near = coal[0] / (double) columns[0], far = coal[1] / (double) columns[1];
				h.assertTrue(coal[0] > 0, formation + " should run on past its edge");
				h.assertTrue(near > far, formation + " should thin out further from its edge: " + near
					+ " of the columns nearer it have coal, " + far + " further out");
			}
			h.assertTrue(bodies == 2, formation + " should have bodies in some of 40 cells");
		}
		h.succeed();
	}

	/**
	 * Fire clay lies a block thick under every coal seam above y -64 (0.113.0, Taran's card: Fire Bricks, a new block;
	 * none lower since 0.136.0, Taran 2026-12-14), all along it
	 * and under its patches past its edge, as underclay lies under real coal: the block under each seam's lowest coal is
	 * fire clay, every block of fire clay has coal on it, no other formation lies on any, and it is laid only in the rock
	 * its coal lies in, never in a cave's air or water or in dirt.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 400)
	public static void fireClayLiesUnderEveryCoalSeam(GameTestHelper h) {
		long seed = 0x5EED0F0AEL;
		Body.Climate anywhere = (x, z) -> true;
		for (Formation formation : Formation.values())
			h.assertTrue(formation.spec.underclay == (formation == Formation.COAL),
				formation + (formation.spec.underclay ? " should not" : " should") + " lie on fire clay");
		for (Formation formation : List.of(Formation.COAL)) {
			int bodies = 0;
			for (int i = 0; i < 40 && bodies < 2; i++) {
				Body body = Body.plan(formation, seed, i, 0, 3, anywhere);
				if (body == null)
					continue;
				bodies++;
				int clay = 0, seams = 0, frayed = 0;
				double edge = Math.sqrt(1 + formation.spec.rough);
				for (int x = body.minX; x <= body.maxX; x += 2)
					for (int z = body.minZ; z <= body.maxZ; z += 2) {
						double dx = x + 0.5 - body.cx, dz = z + 0.5 - body.cz;
						double u = (dx * body.cos + dz * body.sin) / body.a, w = (-dx * body.sin + dz * body.cos) / body.c;
						boolean out = Math.sqrt(u * u + w * w) > edge;
						int below = Body.NONE;
						for (int v = body.minV - 2; v <= body.maxV + 2; v++) {
							int what = body.at(x, v, z, v, Body.NO_DEPTH);
							String where = formation + " at " + x + ", " + v + ", " + z;
							if (what == Body.UNDERCLAY) {
								clay++;
								// the same seam's bed under y -64 is no fire clay (Taran, 2026-12-14)
								h.assertTrue(body.at(x, Body.FIRE_CLAY_FLOOR - 1, z, v, Body.NO_DEPTH) == Body.NONE,
									where + " would be fire clay under y -64");
								h.assertTrue(v >= body.minV, where + " is fire clay under the body's bounds");
								h.assertTrue(body.at(x, v + 1, z, v + 1, Body.NO_DEPTH) == Body.MAIN,
									where + " is fire clay with no coal on it");
							}
							if (what == Body.MAIN && below != Body.MAIN) {
								seams++;
								if (out)
									frayed++;
								h.assertTrue(below == Body.UNDERCLAY,
									where + " is the lowest coal of a seam with " + below + " under it, not fire clay");
							}
							below = what;
						}
					}
				h.assertTrue(seams > 0 && clay == seams, formation + " should have a block of fire clay under each column "
					+ "of each of its seams: " + clay + " under " + seams);
				h.assertTrue(frayed > 0, formation + " should lie on fire clay out in its fray too");
			}
			h.assertTrue(bodies == 2, formation + " should have bodies in some of 40 cells");
		}
		// none under the Deep Gardens' coal, all of it below y -64
		for (int i = 0, deep = 0; i < 40 && deep < 2; i++) {
			Body body = Body.plan(Formation.COAL_DEEP, seed, i, 0, 3, anywhere);
			if (body == null)
				continue;
			deep++;
			for (int x = body.minX; x <= body.maxX; x += 3)
				for (int z = body.minZ; z <= body.maxZ; z += 3)
					for (int v = body.minV; v <= body.maxV; v++)
						h.assertTrue(body.at(x, v, z, v, Body.NO_DEPTH) != Body.UNDERCLAY,
							"COAL_DEEP at " + x + ", " + v + ", " + z + " is fire clay under y -64");
		}
		Body coal = null;
		for (int i = 0; coal == null; i++)
			coal = Body.plan(Formation.COAL, seed, i, 0, 3, anywhere);
		BlockState fireClay = ModOven.FIRE_CLAY.getDefaultState();
		for (Block rock : List.of(Blocks.STONE, Blocks.SANDSTONE, Blocks.TERRACOTTA))
			h.assertTrue(coal.place(Body.UNDERCLAY, rock.defaultBlockState()) == fireClay,
				"a coal seam in " + rock + " should lie on fire clay");
		for (Block open : List.of(Blocks.AIR, Blocks.CAVE_AIR, Blocks.WATER, Blocks.DIRT, Blocks.GRANITE))
			h.assertTrue(coal.place(Body.UNDERCLAY, open.defaultBlockState()) == null,
				"fire clay should not be laid in " + open + ", where coal does not lie");
		h.succeed();
	}

	/**
	 * A kimberlite pipe is kimberlite from its root to its top, wider at the top, with blocks of the rock it broke through
	 * left in it and diamonds scattered through it, more of them in its lower half (deeper is richer).
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 400)
	public static void pipesAreKimberliteWithMoreDiamondsDeeper(GameTestHelper h) {
		long seed = 0x5EED0F0AEL;
		Body.Climate anywhere = (x, z) -> true;
		int pipes = 0;
		for (Formation formation : List.of(Formation.KIMBERLITE, Formation.KIMBERLITE_DEEP))
			for (int i = 0; i < 30 && pipes < 4; i++) {
				Body pipe = Body.plan(formation, seed, i, 0, 5, anywhere);
				if (pipe == null)
					continue;
				pipes++;
				int mid = (pipe.minV + pipe.maxV) / 2;
				int[] rock = new int[2], diamonds = new int[2], left = new int[2];
				int widthLow = 0, widthHigh = 0;
				for (int x = pipe.minX; x <= pipe.maxX; x++)
					for (int z = pipe.minZ; z <= pipe.maxZ; z++)
						for (int y = pipe.minV; y <= pipe.maxV; y++) {
							int what = pipe.at(x, y, z, y, Body.NO_DEPTH);
							int half = y < mid ? 0 : 1;
							if (what == Body.ROCK)
								rock[half]++;
							else if (what == Body.MAIN)
								diamonds[half]++;
							else if (Math.abs(x + 0.5 - pipe.cx) < 2 && Math.abs(z + 0.5 - pipe.cz) < 2
								&& Math.abs(y - mid) < pipe.b / 2)
								left[half]++;
							if (what != Body.NONE && y == pipe.minV + 6)
								widthLow++;
							if (what != Body.NONE && y == pipe.maxV - 6)
								widthHigh++;
						}
				String which = formation + "'s pipe at " + (int) pipe.cx + ", " + (int) pipe.cz;
				h.assertTrue(rock[0] > 0 && rock[1] > 0, which + " should be kimberlite through its height");
				h.assertTrue(widthHigh > widthLow * 2, which + " should be far wider at its top (" + widthHigh
					+ ") than near its root (" + widthLow + ")");
				double low = diamonds[0] / (double) (diamonds[0] + rock[0]),
					high = diamonds[1] / (double) (diamonds[1] + rock[1]);
				h.assertTrue(diamonds[0] + diamonds[1] > 10 && low > high, which + " should hold more diamonds in its"
					+ " lower half: " + diamonds[0] + " in " + (diamonds[0] + rock[0]) + " below, " + diamonds[1] + " in "
					+ (diamonds[1] + rock[1]) + " above");
				h.assertTrue(low < 0.05, which + " should be mostly bare kimberlite, " + low + " diamonds below");
			}
		h.assertTrue(pipes == 4, "pipes should be planned in some of 30 cells, found " + pipes);
		h.succeed();
	}

	/**
	 * A pegmatite dike (0.128.0) is a sheet of its own pale rock, whatever it cuts through: spodumene all through it,
	 * lilac lepidolite with it, the odd black columbite (0.169.0), and white pollucite only at its heart, so nearer its
	 * middle than the rest of its ore. Each places as its ore in pegmatite, and the bare rock as pegmatite, in any hard rock.
	 * (With Esoterra: Depths' element caves only its columbite is left in it: {@link ElementCavesTests}.)
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 200)
	public static void pegmatiteDikesKeepPolluciteAtTheirHeart(GameTestHelper h) {
		long seed = 0x5EED0F0AEL;
		Body.Climate anywhere = (x, z) -> true;
		int dikes = 0, rock = 0, spodumene = 0, lepidolite = 0, pollucite = 0, columbite = 0;
		double fromMiddleCore = 0, fromMiddleRest = 0;
		for (int i = 0; i < 40 && dikes < 3; i++) {
			Body dike = Body.plan(Formation.PEGMATITE, seed, i, 0, 3, anywhere);
			if (dike == null)
				continue;
			dikes++;
			for (int x = dike.minX; x <= dike.maxX; x++)
				for (int z = dike.minZ; z <= dike.maxZ; z++)
					for (int v = dike.minV; v <= dike.maxV; v++) {
						int what = dike.at(x, v, z, v, Body.NO_DEPTH);
						double away = Math.sqrt(sq(x + .5 - dike.cx) + sq(v + .5 - dike.cv) + sq(z + .5 - dike.cz));
						switch (what) {
							case Body.ROCK -> rock++;
							case Body.MAIN -> spodumene++;
							case Body.ACCESSORY -> lepidolite++;
							case Body.CORE -> pollucite++;
							case Body.TRACE -> columbite++;
							default -> {
							}
						}
						if (what == Body.CORE)
							fromMiddleCore += away;
						else if (what == Body.MAIN || what == Body.ACCESSORY)
							fromMiddleRest += away;
					}
		}
		h.assertTrue(dikes == 3, "pegmatite dikes should be planned in some of 40 cells, found " + dikes);
		int ore = spodumene + lepidolite + pollucite + columbite;
		h.assertTrue(rock > ore && spodumene > lepidolite && lepidolite > 0 && pollucite > 0 && pollucite < spodumene
			&& columbite > ore / 20 && columbite < ore / 4,
			"a dike should be mostly bare pegmatite, its ore mostly spodumene, with lepidolite, some pollucite and the odd "
				+ "columbite: " + rock + " rock, " + spodumene + " spodumene, " + lepidolite + " lepidolite, " + pollucite
				+ " pollucite, " + columbite + " columbite");
		double core = fromMiddleCore / pollucite, rest = fromMiddleRest / (spodumene + lepidolite);
		h.assertTrue(core < rest * .8, "pollucite should lie at a dike's heart, on average " + core
			+ " blocks from its middle against " + rest + " for the rest of its ore");
		Body dike = null;
		for (int i = 0; dike == null; i++)
			dike = Body.plan(Formation.PEGMATITE, seed, i, 0, 3, anywhere);
		BlockState stone = Blocks.STONE.defaultBlockState(), deepslate = Blocks.DEEPSLATE.defaultBlockState();
		h.assertTrue(dike.place(Body.ROCK, stone, false).is(ModOres.PEGMATITE.get())
			&& dike.place(Body.ROCK, deepslate, false).is(ModOres.PEGMATITE.get()), "the bare dike should be pegmatite in any rock");
		h.assertTrue(dike.place(Body.MAIN, stone, false) == Rocks.ore(Mineral.SPODUMENE, ModOres.PEGMATITE.getDefaultState())
			&& dike.place(Body.ACCESSORY, stone, false) == Rocks.ore(Mineral.LEPIDOLITE, ModOres.PEGMATITE.getDefaultState())
			&& dike.place(Body.CORE, deepslate, false) == Rocks.ore(Mineral.POLLUCITE, ModOres.PEGMATITE.getDefaultState())
			&& dike.place(Body.TRACE, stone, false) == Rocks.ore(Mineral.COLUMBITE, ModOres.PEGMATITE.getDefaultState())
			&& Rocks.ore(Mineral.POLLUCITE, ModOres.PEGMATITE.getDefaultState()) != null,
			"its four minerals should place as their ores in pegmatite");
		h.assertTrue(dike.place(Body.ROCK, Blocks.DIRT.defaultBlockState()) == null, "a dike should cut only rock");
		h.succeed();
	}

	private static double sq(double d) {
		return d * d;
	}

	/** A block in the test area whose six neighbours are all in its own chunk. */
	private static BlockPos inner(GameTestHelper h) {
		for (int x = 2; x < 14; x++)
			for (int z = 2; z < 14; z++) {
				BlockPos abs = h.absolutePos(new BlockPos(x, 3, z));
				if ((abs.getX() & 15) >= 1 && (abs.getX() & 15) <= 14 && (abs.getZ() & 15) >= 1
					&& (abs.getZ() & 15) <= 14)
					return new BlockPos(x, 3, z);
			}
		throw new IllegalStateException("no block of the platform is inside a chunk");
	}

	private static void turnsInto(GameTestHelper h, BlockPos at, Block vanilla, Block around, Block other,
		Mineral mineral, String real) {
		Direction[] sides = Direction.values();
		for (int n = 0; n < sides.length; n++)
			h.setBlock(at.relative(sides[n]), n < 4 ? around : other);
		h.setBlock(at, vanilla);
		h.assertTrue(OreBodies.vanillaOres().get(vanilla) == mineral, vanilla + " should be turned into " + mineral);
		BlockPos abs = h.absolutePos(at);
		ServerLevel level = h.getLevel();
		BlockState ore = OreBodies.realOre(level.getChunk(abs), mineral, vanilla.defaultBlockState(), abs,
			new BlockPos.MutableBlockPos(), abs.getX() & ~15, abs.getZ() & ~15);
		h.assertTrue(ore != null && id(ore).equals(McRemix.asResource(real)), vanilla + " with " + around + " round it"
			+ " should become " + real + ", becomes " + ore);
	}

	/** Vanilla's ores and Create's zinc become the real minerals, in the rock round them. */
	@GameTest(template = GT.PLATFORM)
	public static void vanillaOresTurnIntoTheRealMinerals(GameTestHelper h) {
		BlockPos at = inner(h);
		Block zinc = ForgeRegistries.BLOCKS.getValue(new ResourceLocation("create", "deepslate_zinc_ore"));
		turnsInto(h, at, Blocks.COPPER_ORE, Blocks.GRANITE, Blocks.DIORITE, Mineral.CHALCOPYRITE,
			"granite_chalcopyrite_ore");
		turnsInto(h, at, Blocks.RAW_IRON_BLOCK, Blocks.TUFF, Blocks.AIR, Mineral.MAGNETITE, "tuff_magnetite_ore");
		turnsInto(h, at, Blocks.DEEPSLATE_GOLD_ORE, Blocks.DEEPSLATE, Blocks.STONE, Mineral.GOLD_QUARTZ,
			"deepslate_gold_quartz_ore");
		// hematite is not found in diorite: it keeps to the stone the ore was drawn on
		turnsInto(h, at, Blocks.IRON_ORE, Blocks.DIORITE, Blocks.DIORITE, Mineral.HEMATITE, "hematite_ore");
		turnsInto(h, at, Blocks.IRON_ORE, Blocks.CALCITE, Blocks.CALCITE, Mineral.HEMATITE, "calcite_hematite_ore");
		turnsInto(h, at, Blocks.GOLD_ORE, Blocks.AIR, Blocks.WATER, Mineral.GOLD_QUARTZ, "gold_quartz_ore");
		turnsInto(h, at, zinc, Blocks.AIR, Blocks.AIR, Mineral.SPHALERITE, "deepslate_sphalerite_ore");
		turnsInto(h, at, Blocks.RAW_COPPER_BLOCK, Blocks.AIR, Blocks.AIR, Mineral.CHALCOPYRITE,
			"granite_chalcopyrite_ore");
		// coal keeps to its rock; lapis is found only in marble and diamonds only in kimberlite, whatever is round them
		turnsInto(h, at, Blocks.COAL_ORE, Blocks.SANDSTONE, Blocks.STONE, Mineral.COAL, "sandstone_coal_ore");
		turnsInto(h, at, Blocks.DEEPSLATE_COAL_ORE, Blocks.AIR, Blocks.AIR, Mineral.COAL, "deepslate_coal_ore");
		turnsInto(h, at, Blocks.LAPIS_ORE, Blocks.STONE, Blocks.STONE, Mineral.LAPIS, "calcite_lapis_ore");
		turnsInto(h, at, Blocks.DEEPSLATE_DIAMOND_ORE, Blocks.DEEPSLATE, Blocks.TUFF, Mineral.DIAMOND,
			"kimberlite_diamond_ore");
		turnsInto(h, at, Blocks.DIAMOND_ORE, ModOres.KIMBERLITE.get(), Blocks.STONE, Mineral.DIAMOND,
			"kimberlite_diamond_ore");
		h.succeed();
	}

	/**
	 * Stream tin (0.45.0) lies only in the sand and gravel under a river, never in the rock below it, while a tin lode
	 * takes the rock. Some of its sand is heavy sand instead (0.169.0), blocks of its own among the tin's.
	 */
	@GameTest(template = GT.PLATFORM)
	public static void streamTinLiesOnlyInSandAndGravel(GameTestHelper h) {
		long seed = 0x5EED0F0AEL;
		Body.Climate anywhere = (x, z) -> true;
		Body stream = null, lode = null;
		for (int i = 0; i < 64 && (stream == null || lode == null); i++) {
			if (stream == null)
				stream = Body.plan(Formation.STREAM_TIN, seed, i, 0, 3, anywhere);
			if (lode == null)
				lode = Body.plan(Formation.TIN_LODES, seed, i, 0, 3, anywhere);
		}
		h.assertTrue(stream != null && lode != null, "a stream tin body and a tin lode should be planned in 64 cells");
		h.assertTrue(stream.place(Body.MAIN, Blocks.GRAVEL.defaultBlockState()) == Rocks.ore(Mineral.CASSITERITE, Host.GRAVEL)
			&& stream.place(Body.MAIN, Blocks.SAND.defaultBlockState()) == Rocks.ore(Mineral.CASSITERITE, Host.SAND),
			"stream tin should lie in river gravel and sand");
		h.assertTrue(stream.place(Body.ACCESSORY, Blocks.SAND.defaultBlockState()) == Rocks.ore(Mineral.HEAVY_SAND, Host.SAND)
			&& stream.place(Body.ACCESSORY, Blocks.GRAVEL.defaultBlockState()) == Rocks.ore(Mineral.CASSITERITE, Host.GRAVEL),
			"the heavy sand with it should lie in the sand, and gravel hold tin alone");
		for (Block rock : List.of(Blocks.STONE, Blocks.GRANITE, Blocks.DEEPSLATE, Blocks.CLAY, Blocks.WATER))
			for (int what : new int[] { Body.MAIN, Body.ACCESSORY })
				h.assertTrue(stream.place(what, rock.defaultBlockState()) == null,
					"stream tin should leave " + rock + " under a river as it is");
		h.assertTrue(lode.place(Body.MAIN, Blocks.GRANITE.defaultBlockState()) == Rocks.ore(Mineral.CASSITERITE, Host.GRANITE),
			"a tin lode should take granite");
		h.succeed();
	}

	/**
	 * Cassiterite in the Upper Caves (0.97.0; Taran, 2026-12-04: "Can you make cassiterite generate in the Upper Caves
	 * with Depths installed?"): a world that goes below the old floor, as Esoterra: Depths' does, gets lodes of its own
	 * through the caves above it, under every biome, so it holds well over twice the tin lodes a world without the deep
	 * layers has up there, which keeps its own as they were. They are no bigger than those, stop a block under the
	 * ground and hold cassiterite in the caves' rows. The tin lodes and stream tin are still drawn with the deep layers;
	 * the Blue Reaches' bigger lodes, which held most of a deep world's tin, are gone since 0.100.0
	 * ({@link #noCopperOrTinOreInTheBlueReaches}).
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 400)
	public static void upperCavesHoldTinLodesWithDepths(GameTestHelper h) {
		int floor = Formation.UpperCaves.FLOOR, bottom = Formation.Galleries.BOTTOM, top = 319;
		h.assertTrue(floor == -64, "the Upper Caves should go down to the old floor, y -64, go to " + floor);
		Level level = h.getLevel();
		int minY = level.getMinBuildHeight(), maxY = level.getMaxBuildHeight() - 1;
		Formation upper = Formation.TIN_LODES_UPPER;
		Spec s = upper.spec;
		h.assertFalse(OreBodies.drawnIn(s, minY, maxY),
			"the Upper Caves' own tin lodes should be left out of a world as shallow as vanilla's");
		h.assertTrue(OreBodies.drawnIn(s, bottom, top),
			"the Upper Caves' own tin lodes should be drawn in a world with Esoterra: Depths' layers");
		for (Formation kept : List.of(Formation.TIN_LODES, Formation.STREAM_TIN)) {
			h.assertTrue(OreBodies.drawnIn(kept.spec, minY, maxY), kept + " should still be drawn without the deep layers");
			h.assertTrue(OreBodies.drawnIn(kept.spec, bottom, top), kept + " should still be drawn with the deep layers");
		}
		h.assertTrue(s.mineral == Mineral.CASSITERITE && s.mode == Mode.HEIGHT && s.below == 1 && s.vMin >= floor
			&& s.vMax <= 64 && s.chanceOut > 0, "the Upper Caves' tin lodes should be cassiterite centred in the caves "
			+ "over the old floor under every biome, stopping a block under the ground, are centred at y " + s.vMin
			+ " to " + s.vMax + ", " + s.chanceOut + " of the cells outside the tin biomes");
		Spec lodes = Formation.TIN_LODES.spec;
		h.assertTrue(s.aMax <= lodes.aMax && s.bMax <= lodes.bMax && s.cMax <= lodes.cMax,
			"the Upper Caves' tin lodes should be no bigger than the tin lodes");

		// lodes in a square 4,320 blocks across, under the tin biomes and outside them
		long seed = 0x5EED0F0AEL;
		int across = 4320;
		for (boolean tinBiome : List.of(true, false)) {
			Body.Climate climate = (x, z) -> tinBiome;
			double before = perSquareKm(Formation.TIN_LODES, seed, across, climate);
			double added = perSquareKm(upper, seed, across, climate);
			String where = tinBiome ? "under the tin biomes" : "elsewhere";
			h.assertTrue(before > 0 && before + added >= 2.5 * before, "with Depths the Upper Caves should have well over "
				+ "twice the tin lodes " + where + ", have " + (before + added) + " a square km to " + before);
		}

		// a few of the lodes hold cassiterite in the caves' rows, none of it in the ground's top block
		int ground = 72, bodies = 0, ores = 0;
		for (int i = 0; i < 16 && bodies < 4; i++) {
			Body body = Body.plan(upper, seed, i, 0, 5, (x, z) -> false);
			if (body == null)
				continue;
			bodies++;
			int highest = OreBodies.highest(body, ground, false);
			h.assertTrue(highest <= ground - 1, upper + "'s lode in cell " + i + " should stop under the ground, "
				+ "reaches y " + highest);
			int step = Math.max(1, (body.maxX - body.minX) / 24);
			for (int x = body.minX; x <= body.maxX; x += step)
				for (int z = body.minZ; z <= body.maxZ; z += step)
					for (int y = Math.max(body.minV, floor); y <= highest; y++)
						if (body.at(x, y, z, y, Body.NO_DEPTH) == Body.MAIN)
							ores++;
		}
		h.assertTrue(bodies == 4 && ores > 0, "the Upper Caves' tin lodes should hold cassiterite over the old floor, "
			+ bodies + " lodes held " + ores);
		h.succeed();
	}

	/**
	 * No copper or tin ore in Esoterra: Depths' Blue Reaches, y -81 to -272 (0.100.0; Taran, 2026-12-04: "Can you take
	 * chalcopyrite and cassiterite out of the blue reaches?"). In a world as deep as Depths', no body of a formation that
	 * carries chalcopyrite, malachite, native copper or cassiterite, as its own mineral or with another (porphyry's
	 * malachite cap), reaches into their rows, whatever its size and in or out of its biomes; those set by depth lie
	 * within a few dozen blocks of the ground. Copper's three minerals and tin's one still lie elsewhere in such a world,
	 * and the Blue Reaches keep their magnetite, zinc and diamonds.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 400)
	public static void noCopperOrTinOreInTheBlueReaches(GameTestHelper h) {
		int reachesTop = Formation.BlueReaches.TOP, reachesBottom = Formation.BlueReaches.BOTTOM;
		int bottom = Formation.Galleries.BOTTOM, top = 319;
		h.assertTrue(reachesTop == -81 && reachesBottom == -272, "the Blue Reaches should be y -81 to -272, are y "
			+ reachesTop + " to " + reachesBottom);
		Set<Mineral> copperAndTin = Set.of(Mineral.CHALCOPYRITE, Mineral.MALACHITE, Mineral.NATIVE_COPPER,
			Mineral.CASSITERITE);
		Set<Mineral> stillFound = new HashSet<>();
		long seed = 0x5EED0F0AEL;
		int bodies = 0;
		for (Formation formation : Formation.values()) {
			Spec s = formation.spec;
			if (!OreBodies.drawnIn(s, bottom, top))
				continue;
			Set<Mineral> carried = new HashSet<>();
			for (Mineral mineral : new Mineral[] { s.mineral, s.accessory, s.halo, s.cap })
				if (mineral != null && copperAndTin.contains(mineral))
					carried.add(mineral);
			if (carried.isEmpty())
				continue;
			stillFound.addAll(carried);
			for (boolean inBiomes : List.of(true, false))
				for (int i = -12; i < 12; i++)
					for (int k = -12; k < 12; k++)
						for (int j = 0; j < s.stack; j++) {
							Body body = Body.plan(formation, seed, i, j, k, (x, z) -> inBiomes);
							if (body == null)
								continue;
							bodies++;
							String which = formation + "'s body in cell " + i + ", " + j + ", " + k;
							if (s.mode == Mode.DEPTH)
								h.assertTrue(body.maxV <= 40, which + " should lie within 40 blocks of the ground, "
									+ "reaches " + body.maxV + " down");
							else
								h.assertTrue(body.minV > reachesTop || body.maxV < reachesBottom, which + " reaches y "
									+ body.minV + " to " + body.maxV + ", into the Blue Reaches");
						}
		}
		h.assertTrue(bodies > 0 && stillFound.equals(copperAndTin), "copper's three minerals and cassiterite should "
			+ "still lie in a world as deep as Depths', outside the Blue Reaches; " + stillFound + " do, in " + bodies
			+ " bodies");
		for (Formation kept : List.of(Formation.MAGNETITE_DEEP, Formation.SPHALERITE_DEEP, Formation.KIMBERLITE_DEEP)) {
			Spec s = kept.spec;
			h.assertTrue(OreBodies.drawnIn(s, bottom, top) && s.vMin <= reachesTop && s.vMax >= reachesBottom,
				kept + " should still be drawn in the Blue Reaches");
		}
		h.succeed();
	}

	/** How many bodies of a formation are centred in a square {@code across} blocks wide, a square kilometre. */
	private static double perSquareKm(Formation formation, long seed, int across, Body.Climate climate) {
		Spec s = formation.spec;
		int cells = Math.floorDiv(across - 1, s.cell), bodies = 0;
		for (int i = 0; i <= cells; i++)
			for (int k = 0; k <= cells; k++)
				for (int j = 0; j < s.stack; j++) {
					Body body = Body.plan(formation, seed, i, j, k, climate);
					if (body != null && body.cx < across && body.cz < across)
						bodies++;
				}
		return bodies * 1e6 / ((double) across * across);
	}

	/**
	 * What a body crossing a chunk of stone may leave there: an ore in stone, rich or lean (0.163.0), the fire clay a coal
	 * seam lies on (0.113.0), the rock of a body that is one of its own with what lies in it (marble, granite, tuff), the
	 * diorite round a marble lens where it shows, and a geode's hollow with its crystals (0.169.0).
	 */
	static Set<BlockState> whatStoneBecomes() {
		Set<BlockState> all = new HashSet<>();
		Set<BlockState> rocks = new HashSet<>(Set.of(Blocks.STONE.defaultBlockState()));
		for (OwnRock own : OwnRock.values())
			rocks.add(own.place(Blocks.STONE.defaultBlockState()));
		for (BlockState rock : rocks) {
			all.add(rock);
			for (Mineral mineral : Mineral.values()) {
				BlockState ore = Rocks.ore(mineral, rock);
				if (ore != null) {
					all.add(ore);
					all.add(OreBlock.lean(ore));
				}
			}
		}
		all.add(ModOven.FIRE_CLAY.getDefaultState());
		all.add(Blocks.DIORITE.defaultBlockState());
		all.add(Blocks.CAVE_AIR.defaultBlockState());
		all.addAll(ModOres.CELESTINE_CLUSTER.get().getStateDefinition().getPossibleStates());
		return all;
	}

	/**
	 * Drawing a chunk far from the tests turns only rock into ore: a magnetite lens planned there takes its stone, the
	 * glass through it stays glass, and a vanilla copper ore in granite becomes chalcopyrite in granite.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 400)
	public static void drawingAChunkTurnsOnlyRockIntoOre(GameTestHelper h) {
		ServerLevel level = h.getLevel();
		long seed = level.getSeed();
		Formation lens = Formation.MAGNETITE;
		BlockPos far = h.absolutePos(BlockPos.ZERO).offset(20000, 0, 20000);
		int i0 = Math.floorDiv(far.getX(), lens.spec.cell), k0 = Math.floorDiv(far.getZ(), lens.spec.cell);
		Body body = null;
		for (int n = 0; n < 64 && body == null; n++)
			body = OreBodies.body(lens, level, seed, i0 + n, 0, k0);
		h.assertTrue(body != null, "a magnetite lens should be planned in one of 64 cells");
		ChunkPos chunk = new ChunkPos(new BlockPos((int) Math.floor(body.cx), 0, (int) Math.floor(body.cz)));
		int cy = (int) Math.floor(body.cv), lo = Math.max(cy - 8, -59), hi = Math.min(cy + 8, -1);
		int x0 = chunk.getMinBlockX(), z0 = chunk.getMinBlockZ();
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		for (int x = x0; x < x0 + 16; x++)
			for (int z = z0; z < z0 + 16; z++)
				for (int y = lo; y <= hi; y++)
					level.setBlock(pos.set(x, y, z), (x + y + z) % 7 == 0 ? Blocks.GLASS.defaultBlockState()
						: Blocks.STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
		BlockPos copper = new BlockPos(x0 + 3, hi + 4, z0 + 3);
		for (Direction side : Direction.values())
			level.setBlock(copper.relative(side), Blocks.GRANITE.defaultBlockState(), Block.UPDATE_CLIENTS);
		level.setBlock(copper, Blocks.COPPER_ORE.defaultBlockState(), Block.UPDATE_CLIENTS);

		OreBodies.draw(level, chunk);

		Set<BlockState> stoneOres = whatStoneBecomes();
		BlockState magnetite = Rocks.ore(Mineral.MAGNETITE, Host.STONE);
		int found = 0;
		for (int x = x0; x < x0 + 16; x++)
			for (int z = z0; z < z0 + 16; z++)
				for (int y = lo; y <= hi; y++) {
					BlockState state = level.getBlockState(pos.set(x, y, z));
					if ((x + y + z) % 7 == 0) {
						h.assertTrue(state.is(Blocks.GLASS), "glass at " + pos + " should stay glass, is " + state);
						continue;
					}
					h.assertTrue(state.is(Blocks.STONE) || stoneOres.contains(state),
						"stone at " + pos + " should be stone or an ore in stone, is " + state);
					if (state.is(magnetite.getBlock()))
						found++;
				}
		h.assertTrue(found > 0, "the magnetite lens planned at " + (int) body.cx + ", " + cy + ", " + (int) body.cz
			+ " should have turned some of the stone round its centre into magnetite ore");
		BlockState real = level.getBlockState(copper);
		h.assertTrue(id(real).equals(McRemix.asResource("granite_chalcopyrite_ore")),
			"the copper ore in granite should be chalcopyrite in granite, is " + real);
		h.succeed();
	}

	/**
	 * Drawing a chunk round a kimberlite pipe far from the tests turns its stone into kimberlite, with diamonds in it,
	 * and leaves the glass and the cave air through it as they are, and a geode's calcite and smooth basalt.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 400)
	public static void drawingAPipeTurnsRockIntoKimberlite(GameTestHelper h) {
		ServerLevel level = h.getLevel();
		long seed = level.getSeed();
		Formation formation = Formation.KIMBERLITE;
		BlockPos far = h.absolutePos(BlockPos.ZERO).offset(-20000, 0, 20000);
		int i0 = Math.floorDiv(far.getX(), formation.spec.cell), k0 = Math.floorDiv(far.getZ(), formation.spec.cell);
		Body pipe = null;
		for (int n = 0; n < 64 && pipe == null; n++)
			pipe = OreBodies.body(formation, level, seed, i0 + n, 0, k0);
		h.assertTrue(pipe != null, "a kimberlite pipe should be planned in one of 64 cells");
		ChunkPos chunk = new ChunkPos(new BlockPos((int) Math.floor(pipe.cx), 0, (int) Math.floor(pipe.cz)));
		int cy = (int) Math.floor(pipe.cv), lo = Math.max(cy - 8, -58), hi = Math.min(cy + 8, -2);
		int x0 = chunk.getMinBlockX(), z0 = chunk.getMinBlockZ();
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		for (int x = x0; x < x0 + 16; x++)
			for (int z = z0; z < z0 + 16; z++)
				for (int y = lo; y <= hi; y++)
					level.setBlock(pos.set(x, y, z), (x + y + z) % 7 == 0 ? Blocks.GLASS.defaultBlockState()
						: Math.floorMod(x + 2 * y + 3 * z, 13) == 0 ? Blocks.CAVE_AIR.defaultBlockState()
							: Math.floorMod(x - y + 2 * z, 11) == 0 ? Blocks.CALCITE.defaultBlockState()
								: Math.floorMod(2 * x + y - z, 17) == 0 ? Blocks.SMOOTH_BASALT.defaultBlockState()
									: Blocks.STONE.defaultBlockState(), Block.UPDATE_CLIENTS);

		OreBodies.draw(level, chunk);

		BlockState kimberlite = ModOres.KIMBERLITE.getDefaultState();
		BlockState diamond = Rocks.ore(Mineral.DIAMOND, Host.KIMBERLITE);
		Set<BlockState> stoneOres = whatStoneBecomes();
		int rock = 0, gems = 0, geode = 0;
		for (int x = x0; x < x0 + 16; x++)
			for (int z = z0; z < z0 + 16; z++)
				for (int y = lo; y <= hi; y++) {
					BlockState state = level.getBlockState(pos.set(x, y, z));
					if ((x + y + z) % 7 == 0) {
						h.assertTrue(state.is(Blocks.GLASS), "glass at " + pos + " should stay glass, is " + state);
						continue;
					}
					// open either way: cave air set first in a section of only air (the flat world's) is kept as air
					if (Math.floorMod(x + 2 * y + 3 * z, 13) == 0) {
						h.assertTrue(state.isAir(), "the cave at " + pos + " should stay open, is " + state);
						continue;
					}
					// a geode's shell (0.44.0): another body may put its ore in it, but the pipe never takes it
					if (Math.floorMod(x - y + 2 * z, 11) == 0 || Math.floorMod(2 * x + y - z, 17) == 0) {
						if (pipe.at(x, y, z, y, Body.NO_DEPTH) != Body.NONE)
							geode++;
						h.assertTrue(state != kimberlite && state != diamond, "a geode's calcite or smooth basalt at " + pos
							+ " should stay out of the pipe, is " + state);
						continue;
					}
					if (state == kimberlite)
						rock++;
					else if (state == diamond)
						gems++;
					else
						h.assertTrue(state.is(Blocks.STONE) || stoneOres.contains(state), "stone at " + pos
							+ " should be stone, kimberlite or an ore, is " + state);
				}
		h.assertTrue(rock > 20, "the pipe planned at " + (int) pipe.cx + ", " + cy + ", " + (int) pipe.cz
			+ " should have turned the stone round its middle into kimberlite, found " + rock);
		h.assertTrue(gems < rock / 10, "the pipe should be mostly bare kimberlite: " + gems + " diamond ores in " + rock);
		h.assertTrue(geode > 5, "the pipe should have run through the geode's shell, " + geode + " blocks of it");
		h.succeed();
	}

	/**
	 * The ore bodies are drawn in every overworld biome, and vanilla's iron, copper, gold, coal, lapis and diamonds and
	 * Create's zinc are not; vanilla's redstone stays.
	 */
	@GameTest(template = GT.PLATFORM)
	public static void theOreBodiesReplaceVanillasOresInWorldgen(GameTestHelper h) {
		var biomes = h.getLevel().registryAccess().registryOrThrow(Registries.BIOME);
		ResourceLocation ours = McRemix.asResource("ore_bodies");
		List<String> gone = List.of("minecraft:ore_iron_upper", "minecraft:ore_iron_middle", "minecraft:ore_iron_small",
			"minecraft:ore_copper", "minecraft:ore_copper_large", "minecraft:ore_gold", "minecraft:ore_gold_lower",
			"minecraft:ore_gold_extra", "create:zinc_ore", "minecraft:ore_coal_upper", "minecraft:ore_coal_lower",
			"minecraft:ore_lapis", "minecraft:ore_lapis_buried", "minecraft:ore_diamond", "minecraft:ore_diamond_large",
			"minecraft:ore_diamond_buried");
		for (ResourceKey<Biome> key : List.of(Biomes.PLAINS, Biomes.SWAMP, Biomes.BADLANDS, Biomes.DRIPSTONE_CAVES,
			Biomes.DEEP_DARK, Biomes.JUNGLE, Biomes.DESERT)) {
			Biome biome = biomes.getOrThrow(key);
			List<HolderSet<PlacedFeature>> steps = biome.getGenerationSettings().features();
			HolderSet<PlacedFeature> ores = steps.get(GenerationStep.Decoration.UNDERGROUND_ORES.ordinal());
			h.assertTrue(ores.stream().anyMatch(f -> f.is(ours)), key.location() + " should draw the ore bodies");
			List<String> left = new ArrayList<>();
			for (HolderSet<PlacedFeature> step : steps)
				for (Holder<PlacedFeature> feature : step)
					for (String old : gone)
						if (feature.is(new ResourceLocation(old)))
							left.add(old);
			h.assertTrue(left.isEmpty(), key.location() + " should no longer place " + left);
			h.assertTrue(ores.stream().anyMatch(f -> f.is(new ResourceLocation("minecraft", "ore_redstone"))),
				key.location() + " should keep vanilla's redstone");
		}
		h.succeed();
	}

	/**
	 * While a chunk generates, nothing else places the ores the real minerals replace (Taran, 2026-11-28): a feature,
	 * fossil or structure setting vanilla's iron, copper, gold, coal, lapis or diamond ore, a raw iron or copper block or
	 * Create's zinc leaves the rock that was there, or puts the ore's own rock in air, and a disk of diamond ore over
	 * deepslate and a pool, as a mod's cave disk may be, places none and fills the pool with deepslate. Redstone, emerald, the
	 * Nether's ores and the real minerals are placed as before, and the Nether keeps them all.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 200)
	public static void generationLeavesOutTheOresTheMineralsReplace(GameTestHelper h) {
		ServerLevel level = h.getLevel();
		ChunkPos chunk = new ChunkPos(h.absolutePos(BlockPos.ZERO).offset(20000, 0, -20000));
		int x0 = chunk.getMinBlockX(), z0 = chunk.getMinBlockZ(), y = h.absolutePos(BlockPos.ZERO).getY() + 12;
		WorldGenRegion region = new WorldGenRegion(level, List.of(level.getChunk(chunk.x, chunk.z)),
			ChunkStatus.FEATURES, 0);
		BlockPos at = new BlockPos(x0 + 8, y, z0 + 8);
		Set<Block> rocks = Set.of(Blocks.STONE, Blocks.DEEPSLATE, Blocks.TUFF, Blocks.GRANITE);
		for (Block ore : OreBodies.vanillaOres().keySet()) {
			level.setBlock(at, Blocks.STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
			boolean set = region.setBlock(at, ore.defaultBlockState(), Block.UPDATE_CLIENTS);
			h.assertTrue(!set && level.getBlockState(at).is(Blocks.STONE), ore + " should be left out and the stone kept, "
				+ "found " + level.getBlockState(at));
			level.setBlock(at, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
			region.setBlock(at, ore.defaultBlockState(), Block.UPDATE_CLIENTS);
			h.assertTrue(rocks.contains(level.getBlockState(at).getBlock()), ore + " set in air should be its rock, found "
				+ level.getBlockState(at));
		}
		Block zinc = ForgeRegistries.BLOCKS.getValue(new ResourceLocation("create", "deepslate_zinc_ore"));
		for (Block[] pair : new Block[][] { { Blocks.IRON_ORE, Blocks.STONE }, { Blocks.COAL_ORE, Blocks.STONE },
			{ Blocks.DEEPSLATE_DIAMOND_ORE, Blocks.DEEPSLATE }, { zinc, Blocks.DEEPSLATE },
			{ Blocks.RAW_IRON_BLOCK, Blocks.TUFF }, { Blocks.RAW_COPPER_BLOCK, Blocks.GRANITE } }) {
			level.setBlock(at, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
			region.setBlock(at, pair[0].defaultBlockState(), Block.UPDATE_CLIENTS);
			h.assertTrue(level.getBlockState(at).is(pair[1]), pair[0] + " set in air should be " + pair[1] + ", found "
				+ level.getBlockState(at));
		}
		for (BlockState state : List.of(Blocks.REDSTONE_ORE.defaultBlockState(),
			Blocks.DEEPSLATE_REDSTONE_ORE.defaultBlockState(), Blocks.EMERALD_ORE.defaultBlockState(),
			Blocks.DEEPSLATE_EMERALD_ORE.defaultBlockState(), Blocks.NETHER_GOLD_ORE.defaultBlockState(),
			Blocks.NETHER_QUARTZ_ORE.defaultBlockState(), Rocks.ore(Mineral.HEMATITE, Host.STONE),
			Rocks.ore(Mineral.DIAMOND, Host.KIMBERLITE))) {
			level.setBlock(at, Blocks.STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
			boolean set = region.setBlock(at, state, Block.UPDATE_CLIENTS);
			h.assertTrue(set && level.getBlockState(at) == state, state + " should still be placed, found "
				+ level.getBlockState(at));
		}
		level.setBlock(at, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);

		// a strip of pool through the deepslate, all inside the disk, which the diamond ore would have filled
		BlockPos centre = new BlockPos(x0 + 8, y + 2, z0 + 8);
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		for (int x = -4; x <= 4; x++)
			for (int z = -4; z <= 4; z++)
				level.setBlock(pos.setWithOffset(centre, x, 0, z), x == 0 && Math.abs(z) <= 3
					? Blocks.WATER.defaultBlockState() : Blocks.DEEPSLATE.defaultBlockState(), Block.UPDATE_CLIENTS);
		ChunkGenerator generator = level.getChunkSource().getGenerator();
		for (Block ore : List.of(Blocks.DEEPSLATE_DIAMOND_ORE, Blocks.DEEPSLATE_REDSTONE_ORE))
			Feature.DISK.place(new DiskConfiguration(RuleBasedBlockStateProvider.simple(ore),
				BlockPredicate.matchesBlocks(Blocks.DEEPSLATE, Blocks.WATER), ConstantInt.of(3), 0), region, generator,
				RandomSource.create(1), centre);
		int diamonds = 0, redstone = 0;
		for (int x = -4; x <= 4; x++)
			for (int z = -4; z <= 4; z++) {
				BlockState state = level.getBlockState(pos.setWithOffset(centre, x, 0, z));
				if (state.is(Blocks.DEEPSLATE_DIAMOND_ORE))
					diamonds++;
				else if (state.is(Blocks.DEEPSLATE_REDSTONE_ORE))
					redstone++;
				else
					h.assertTrue(state.is(Blocks.DEEPSLATE), "the deepslate at " + pos + " should be deepslate or "
						+ "redstone ore, is " + state);
			}
		h.assertTrue(diamonds == 0 && redstone == 29, "a disk of diamond ore should place none and one of redstone ore "
			+ "all 29 of its blocks, placed " + diamonds + " diamond and " + redstone + " redstone ores");

		ServerLevel nether = level.getServer().getLevel(Level.NETHER);
		h.assertTrue(VanillaOres.keptOut(level, Blocks.GOLD_ORE.defaultBlockState()) && nether != null
			&& !VanillaOres.keptOut(nether, Blocks.GOLD_ORE.defaultBlockState()), "gold ore should be left out of the "
			+ "overworld's generation only");
		h.succeed();
	}

	/**
	 * An ore feature, which writes straight into the chunk's sections, places none of the ores the real minerals replace
	 * (another mod's iron and coal veins), and still places redstone.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 200)
	public static void oreVeinsOfTheReplacedOresPlaceNothing(GameTestHelper h) {
		ServerLevel level = h.getLevel();
		ChunkPos chunk = new ChunkPos(h.absolutePos(BlockPos.ZERO).offset(-20000, 0, -20000));
		int x0 = chunk.getMinBlockX(), z0 = chunk.getMinBlockZ(), y0 = h.absolutePos(BlockPos.ZERO).getY() + 12;
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		for (int x = x0 + 2; x <= x0 + 14; x++)
			for (int z = z0 + 2; z <= z0 + 14; z++)
				for (int y = y0; y <= y0 + 12; y++)
					level.setBlock(pos.set(x, y, z), Blocks.STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
		BlockPos centre = new BlockPos(x0 + 8, y0 + 6, z0 + 8);
		ChunkGenerator generator = level.getChunkSource().getGenerator();
		RandomSource random = RandomSource.create(1);
		for (Block ore : List.of(Blocks.IRON_ORE, Blocks.COAL_ORE, Blocks.GOLD_ORE, Blocks.DIAMOND_ORE))
			Feature.ORE.place(new OreConfiguration(new BlockMatchTest(Blocks.STONE), ore.defaultBlockState(), 17), level,
				generator, random, centre);
		int stone = 0;
		for (int x = x0 + 2; x <= x0 + 14; x++)
			for (int z = z0 + 2; z <= z0 + 14; z++)
				for (int y = y0; y <= y0 + 12; y++)
					if (level.getBlockState(pos.set(x, y, z)).is(Blocks.STONE))
						stone++;
		h.assertTrue(stone == 13 * 13 * 13, "veins of iron, coal, gold and diamond ore should place nothing, "
			+ (13 * 13 * 13 - stone) + " of the stone blocks changed");
		Feature.ORE.place(new OreConfiguration(new BlockMatchTest(Blocks.STONE), Blocks.REDSTONE_ORE.defaultBlockState(),
			8), level, generator, random, centre);
		int redstone = 0;
		for (int x = x0 + 2; x <= x0 + 14; x++)
			for (int z = z0 + 2; z <= z0 + 14; z++)
				for (int y = y0; y <= y0 + 12; y++)
					if (level.getBlockState(pos.set(x, y, z)).is(Blocks.REDSTONE_ORE))
						redstone++;
		h.assertTrue(redstone > 0, "a vein of redstone ore should still be placed");
		h.succeed();
	}

	private static void fires(GameTestHelper h, Item input, Item output, HeatLevel heat, boolean sulfurDioxide) {
		Optional<KilnProcessing> p = KilnProcessing.find(h.getLevel(), new ItemStack(input));
		h.assertTrue(p.isPresent(), input + " should be fired in a kiln");
		h.assertTrue(p.get().result().is(output), input + " should fire into " + output + ", gives " + p.get().result());
		h.assertTrue(p.get().minHeat() == heat, input + " should need " + heat + ", needs " + p.get().minHeat());
		boolean fumes = p.get().byproduct() != null && p.get().byproduct().isFluidEqual(Chemical.SULFUR_DIOXIDE.stack(1));
		h.assertTrue(fumes == sulfurDioxide, input + (sulfurDioxide ? " should" : " should not")
			+ " give off sulfur dioxide, gives " + p.get().byproduct());
	}

	/** {@code input} melts in a crucible into {@code metal}, an ingot's worth, from {@code heat} up, and fires into nothing. */
	private static void melts(GameTestHelper h, Item input, MoltenMetal metal, HeatLevel heat) {
		h.assertTrue(KilnProcessing.find(h.getLevel(), new ItemStack(input)).isEmpty(),
			input + " should no longer fire in a Furnace: every metal is cast");
		Optional<MeltingRecipe> m = CrucibleRecipes.melting(h.getLevel(), new ItemStack(input));
		h.assertTrue(m.isPresent(), input + " should melt in a crucible");
		h.assertTrue(MoltenMetal.of(m.get().getResult()) == metal && m.get().getResult().getAmount() == MoltenMetal.INGOT,
			input + " should melt into an ingot's worth of " + metal + ", melts into " + m.get().getResult().getAmount()
				+ " mB of " + MoltenMetal.of(m.get().getResult()));
		h.assertTrue(m.get().getHeat() == heat, input + " should melt " + heat + ", melts " + m.get().getHeat());
	}

	/**
	 * Each mineral goes its own way to its metal (Taran's card): oxides fire into a bloom or melt into the metal,
	 * sulfides roast first and give off sulfur dioxide, and none of the sulfides melts or crushes straight into metal.
	 * Since 0.92.0 every metal but iron's is cast: no mineral fires into an ingot, and each melts at its metal's heat
	 * or the heat it fired at, whichever is hotter.
	 */
	@GameTest(template = GT.PLATFORM)
	public static void eachMineralGoesItsOwnWayToItsMetal(GameTestHelper h) {
		Item bloom = ModItems.IRON_BLOOM.get();
		fires(h, ModOres.BOG_IRON.get(), bloom, HeatLevel.SEARING, false);
		fires(h, ModOres.HEMATITE.get(), bloom, HeatLevel.SEARING, false);
		fires(h, ModOres.MAGNETITE.get(), bloom, HeatLevel.SEARING, false);
		melts(h, ModOres.MALACHITE.get(), MoltenMetal.COPPER, HeatLevel.SEARING);
		melts(h, ModOres.NATIVE_COPPER.get(), MoltenMetal.COPPER, HeatLevel.SEARING);
		fires(h, ModOres.CHALCOPYRITE.get(), ModOres.COPPER_MATTE.get(), HeatLevel.HOT, true);
		melts(h, ModOres.COPPER_MATTE.get(), MoltenMetal.COPPER, HeatLevel.SEARING);
		fires(h, ModOres.SPHALERITE.get(), ModOres.ZINC_CALCINE.get(), HeatLevel.HOT, true);
		melts(h, ModOres.ZINC_CALCINE.get(), MoltenMetal.ZINC, HeatLevel.SEARING);
		melts(h, ModOres.GOLD_QUARTZ.get(), MoltenMetal.GOLD, HeatLevel.SEARING);
		fires(h, ModOres.PYRITE.get(), ModOres.HEMATITE.get(), HeatLevel.HOT, true);
		// two blooms at Blazing from any iron ore, as Create's crushed raw iron gave before it went (0.87.0)
		for (Item iron : List.of(ModOres.BOG_IRON.get(), ModOres.HEMATITE.get(), ModOres.MAGNETITE.get(), Items.IRON_ORE,
			Items.DEEPSLATE_IRON_ORE)) {
			HeatLevel bonus = KilnProcessing.find(h.getLevel(), new ItemStack(iron)).get().bonusHeat();
			h.assertTrue(bonus == HeatLevel.BLAZING, iron + " should fire into two blooms at Blazing, does at " + bonus);
		}

		var raw = ItemTags.create(new ResourceLocation("forge", "raw_materials"));
		for (Item ore : List.of(ModOres.HEMATITE.get(), ModOres.MAGNETITE.get(), ModOres.MALACHITE.get(),
			ModOres.GOLD_QUARTZ.get()))
			h.assertTrue(new ItemStack(ore).is(raw), ore + " should melt as raw ore does");
		for (Item sulfide : List.of(ModOres.CHALCOPYRITE.get(), ModOres.SPHALERITE.get(), ModOres.PYRITE.get()))
			h.assertFalse(new ItemStack(sulfide).is(raw), sulfide + " should be roasted first, not melted as raw ore");

		var recipes = h.getLevel().getRecipeManager();
		h.assertTrue(recipes.byKey(new ResourceLocation("create", "smelting/zinc_ingot_from_ore")).isEmpty()
			&& recipes.byKey(new ResourceLocation("create", "blasting/zinc_ingot_from_ore")).isEmpty(),
			"zinc ore (sphalerite now) should no longer smelt straight into zinc");
		h.assertTrue(recipes.byKey(McRemix.asResource("magnetization/magnetite")).isPresent(),
			"an electromagnet should sort magnetite");
		// diamonds are won by crushing kimberlite: gravel, and now and then a diamond
		h.assertTrue(recipes.byKey(McRemix.asResource("crushing/kimberlite")).map(r -> r instanceof ProcessingRecipe<?> p
			&& p.getRollableResults().stream().anyMatch(o -> o.getStack().is(Items.DIAMOND) && o.getChance() < 0.1f)
			&& p.getRollableResults().stream().anyMatch(o -> o.getStack().is(Items.GRAVEL))).orElse(false),
			"crushing kimberlite should give gravel and the odd diamond");
		h.succeed();
	}

	/** What a recipe gives: every result a Create recipe can roll, or the one result of any other. */
	private static List<ItemStack> outputs(Recipe<?> recipe, Level level) {
		List<ItemStack> out = new ArrayList<>();
		if (recipe instanceof ProcessingRecipe<?> p)
			p.getRollableResults().forEach(o -> out.add(o.getStack()));
		try {
			ItemStack result = recipe.getResultItem(level.registryAccess());
			if (result != null && !result.isEmpty())
				out.add(result);
		} catch (RuntimeException e) {
			// a special recipe that only knows its result from what is put in it
		}
		return out;
	}

	/**
	 * Create's crushed ores are gone (0.87.0, Taran: "Replace or remove Create's crushed raw ores"): no recipe of any mod
	 * makes or takes one, and JEI leaves them all out. What they did goes on with the real minerals: the ore blocks the
	 * minerals replaced crush into those minerals, gold quartz crushes into gold nuggets and quartz, the electromagnet
	 * pulls magnetite's iron out as nuggets, any aluminium ore (bauxite ore with it) crushes only into bauxite, and the
	 * precision mechanism's scraps have gold nuggets where crushed gold was.
	 */
	@GameTest(template = GT.PLATFORM)
	public static void crushedOresAreGoneAndTheMineralsDoTheirWork(GameTestHelper h) {
		Level level = h.getLevel();
		var recipes = level.getRecipeManager();
		List<Item> crushed = ForgeRegistries.ITEMS.getEntries().stream().filter(e -> e.getKey().location().getNamespace()
			.equals("create") && e.getKey().location().getPath().startsWith("crushed_raw_")).map(e -> e.getValue()).toList();
		h.assertTrue(crushed.size() == 13 && crushed.contains(AllItems.CRUSHED_IRON.get()),
			"Create should still register its thirteen crushed ores, has " + crushed);
		h.assertTrue(Leftovers.gone().containsAll(crushed), "JEI should leave out every crushed ore");
		List<ItemStack> stacks = crushed.stream().map(ItemStack::new).toList();
		List<String> wrong = new ArrayList<>();
		for (Recipe<?> recipe : recipes.getRecipes()) {
			List<ItemStack> out = outputs(recipe, level);
			if (recipe instanceof SequencedAssemblyRecipe assembly)
				assembly.resultPool.forEach(o -> out.add(o.getStack()));
			if (out.stream().anyMatch(o -> crushed.contains(o.getItem())))
				wrong.add(recipe.getId() + " makes " + out);
			if (recipe.getIngredients().stream().anyMatch(i -> stacks.stream().anyMatch(i)))
				wrong.add(recipe.getId() + " takes one");
		}
		h.assertTrue(wrong.isEmpty(), "nothing should make or take Create's crushed ores: " + wrong);

		// the ore blocks the minerals replaced crush into them, as the minerals' own ores do
		RecipeType<?> crushing = AllRecipeTypes.CRUSHING.getType();
		for (var replaced : OreBodies.vanillaOres().entrySet()) {
			ItemStack ore = new ItemStack(replaced.getKey());
			if (ore.isEmpty() || Leftovers.isGone(ore))
				continue;
			Item mineral = ForgeRegistries.ITEMS.getValue(new ResourceLocation(replaced.getValue().drop));
			List<Recipe<?>> taking = recipes.getRecipes().stream()
				.filter(r -> r.getType() == crushing && r.getIngredients().stream().anyMatch(i -> i.test(ore))).toList();
			h.assertTrue(!taking.isEmpty(), ore.getItem() + " should crush into " + mineral);
			for (Recipe<?> r : taking)
				h.assertTrue(outputs(r, level).stream().anyMatch(o -> o.is(mineral)),
					r.getId() + " should crush " + ore.getItem() + " into " + mineral + ", gives " + outputs(r, level));
		}

		// gold quartz crushes into gold and quartz, and by nothing else
		ItemStack goldQuartz = new ItemStack(ModOres.GOLD_QUARTZ.get());
		List<Recipe<?>> crushingGold = recipes.getRecipes().stream()
			.filter(r -> r.getType() == crushing && r.getIngredients().stream().anyMatch(i -> i.test(goldQuartz))).toList();
		h.assertTrue(crushingGold.size() == 1 && crushingGold.get(0) instanceof ProcessingRecipe<?> p
			&& p.getRollableResults().stream().anyMatch(o -> o.getStack().is(Items.GOLD_NUGGET) && o.getStack().getCount() == 9
				&& o.getChance() == 1)
			&& p.getRollableResults().stream().anyMatch(o -> o.getStack().is(Items.QUARTZ)),
			"gold quartz should crush into nine gold nuggets and now and then a quartz, by " + crushingGold);
		// the electromagnet pulls magnetite's iron out as nuggets, more than a bloom's ingot
		h.assertTrue(recipes.byKey(McRemix.asResource("magnetization/magnetite")).map(r -> r instanceof ProcessingRecipe<?> p
			&& p.getRollableResults().stream().filter(o -> o.getStack().is(Items.IRON_NUGGET))
				.mapToDouble(o -> o.getStack().getCount() * o.getChance()).sum() > 9).orElse(false),
			"an electromagnet should pull more than an ingot of iron nuggets out of magnetite");
		// bauxite ore crushes once, into bauxite (Create's aluminium ore crushing and this mod's both did until 0.87.0)
		ItemStack bauxiteOre = ModOres.BAUXITE_ORE.asStack();
		List<Recipe<?>> crushingBauxite = recipes.getRecipes().stream()
			.filter(r -> r.getType() == crushing && r.getIngredients().stream().anyMatch(i -> i.test(bauxiteOre))).toList();
		h.assertTrue(crushingBauxite.size() == 1 && outputs(crushingBauxite.get(0), level).stream()
			.allMatch(o -> o.is(ModItems.BAUXITE.get())), "bauxite ore should crush once, into bauxite, by " + crushingBauxite);
		// the precision mechanism's scraps: gold nuggets where crushed gold was
		h.assertTrue(recipes.byKey(new ResourceLocation("create", "sequenced_assembly/precision_mechanism"))
			.map(r -> r instanceof SequencedAssemblyRecipe a && a.resultPool.stream().anyMatch(o -> o.getStack()
				.is(Items.GOLD_NUGGET) && o.getChance() == 5)).orElse(false),
			"the precision mechanism's scraps should have gold nuggets where crushed gold was");
		h.succeed();
	}

	/**
	 * Titanium has to be mined (Taran, 2026-11-30): basalt in any form, and sand, give nothing of titanium's by any
	 * recipe of any mod, and the beaches' ilmenite sand is gone. The way from the overworld's seams to rutile is all
	 * there: in a world without Exploration Remix's deep layers they lie in the deepslate under every biome (with them,
	 * in the Basalt Galleries' bottom two thirds: {@link #ilmeniteLiesOnlyInTheGalleriesBottomTwoThirds}), a flint
	 * pickaxe mines their ore into ilmenite, a crushing wheel turns the ore into ilmenite and ilmenite into black sand,
	 * and an electromagnet sorts the sand into rutile.
	 */
	@GameTest(template = GT.PLATFORM)
	public static void titaniumComesOnlyFromMinedIlmenite(GameTestHelper h) {
		Level level = h.getLevel();
		var recipes = level.getRecipeManager();
		Item blackSand = ModBlocks.BLACK_SAND.get().asItem(), ilmenite = ModOres.ILMENITE.get();
		Item rutile = ModItems.RUTILE.get();
		Set<Item> titaniums = Set.of(blackSand, ilmenite, rutile);
		List<ItemStack> ground = List.of(new ItemStack(Items.BASALT), new ItemStack(Items.POLISHED_BASALT),
			new ItemStack(Items.SMOOTH_BASALT), new ItemStack(Items.SAND), new ItemStack(Items.RED_SAND));
		for (Recipe<?> recipe : recipes.getRecipes()) {
			List<ItemStack> out = outputs(recipe, level);
			if (recipe.getIngredients().stream().anyMatch(i -> ground.stream().anyMatch(i)))
				h.assertFalse(out.stream().anyMatch(o -> titaniums.contains(o.getItem())),
					recipe.getId() + " should not turn basalt or sand into anything of titanium's, gives " + out);
		}
		for (String gone : List.of("crushing/black_sand_from_basalt", "crushing/black_sand_from_polished_basalt",
			"crushing/black_sand_from_smooth_basalt", "milling/black_sand_from_basalt",
			"milling/black_sand_from_polished_basalt", "milling/black_sand_from_smooth_basalt", "splashing/ilmenite_sand"))
			h.assertTrue(recipes.byKey(McRemix.asResource(gone)).isEmpty(), "esoterra_core:" + gone + " should be gone");
		h.assertFalse(ForgeRegistries.BLOCKS.containsKey(McRemix.asResource("ilmenite_sand")),
			"the beaches' ilmenite sand should be gone");

		// without the deep layers the seams lie in the overworld's deepslate under any biome, a body in about every
		// other cell
		Spec s = Formation.ILMENITE.spec;
		h.assertTrue(s.biomes == null && s.mode == Mode.HEIGHT && s.vMin >= -64 && s.vMax <= 0
			&& Mineral.ILMENITE.hosts.contains(Host.DEEPSLATE), "ilmenite seams should lie in the deepslate under every "
			+ "biome, between y -64 and 0, are at " + s.vMin + " to " + s.vMax + " under " + s.biomes);
		int bodies = 0, cells = 0;
		Body.Climate anywhere = (x, z) -> true;
		for (int i = -5; i < 5; i++)
			for (int k = -5; k < 5; k++, cells++)
				if (Body.plan(Formation.ILMENITE, 0x5EED0F0AEL, i, 0, k, anywhere) != null)
					bodies++;
		h.assertTrue(bodies >= cells / 4, "ilmenite seams should be in about half the cells, are in " + bodies + " of "
			+ cells);

		// mined, its ore gives ilmenite to a flint pickaxe
		BlockPos pos = new BlockPos(4, 2, 4);
		Block ore = ModOres.ore(Mineral.ILMENITE, Host.DEEPSLATE);
		h.setBlock(pos, ore);
		List<ItemStack> drops = GT.breakWith(h, pos, FlintTools.PICKAXE.asStack());
		h.assertTrue(drops.size() == 1 && drops.get(0).is(ilmenite),
			"deepslate ilmenite ore should give a flint pickaxe ilmenite, gives " + drops);
		// crushed, the ore (as Silk Touch takes it) gives ilmenite, ilmenite gives black sand, and the magnet rutile
		record Step(String id, Item in, Item out) {}
		for (Step step : List.of(new Step("crushing/ilmenite_ore", ore.asItem(), ilmenite),
			new Step("crushing/black_sand_from_ilmenite", ilmenite, blackSand),
			new Step("magnetization/black_sand", blackSand, rutile)))
			h.assertTrue(recipes.byKey(McRemix.asResource(step.id())).map(r -> r.getIngredients().get(0)
				.test(new ItemStack(step.in())) && outputs(r, level).stream().anyMatch(o -> o.is(step.out())))
				.orElse(false), "esoterra_core:" + step.id() + " should turn " + step.in() + " into " + step.out());
		h.succeed();
	}

	/**
	 * In a world that reaches Exploration Remix's Basalt Galleries, ilmenite lies in their bottom two thirds alone, y -689
	 * and down (Taran, 2026-11-30: "keep Ilmenite from generating above the lower two thirds of the lower Basalt
	 * Galleries"): the deepslate's seams are left out of such a world, the Galleries' seams are whole bodies under that
	 * line, drawn no higher whatever their shape, and still in most cells, and nothing else makes ilmenite there. A world
	 * as shallow as vanilla's (this one) keeps the deepslate's seams, so titanium can still be dug without the deep layers.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 400)
	public static void ilmeniteLiesOnlyInTheGalleriesBottomTwoThirds(GameTestHelper h) {
		int ceiling = Formation.Galleries.ILMENITE_TOP, bottom = Formation.Galleries.BOTTOM, top = 319;
		h.assertTrue(ceiling == -689 && Formation.Galleries.TOP == -641,
			"the Galleries should be y -641 to -784 and their bottom two thirds end at -689, end at " + ceiling);
		Level level = h.getLevel();
		int minY = level.getMinBuildHeight(), maxY = level.getMaxBuildHeight() - 1;
		h.assertTrue(OreBodies.drawnIn(Formation.ILMENITE.spec, minY, maxY),
			"the deepslate's ilmenite seams should be drawn in a world as shallow as vanilla's");
		h.assertFalse(OreBodies.drawnIn(Formation.ILMENITE.spec, bottom, top),
			"the deepslate's ilmenite seams should be left out of a world that reaches the Galleries");
		h.assertFalse(OreBodies.drawnIn(Formation.ILMENITE_DEEP.spec, minY, maxY),
			"the Galleries' ilmenite should not be drawn in a world as shallow as vanilla's");
		for (Formation other : List.of(Formation.MAGNETITE, Formation.COAL, Formation.GOLD_VEINS_DEEP,
			Formation.NATIVE_COPPER_DEEP))
			h.assertTrue(OreBodies.drawnIn(other.spec, bottom, top), other + " should still be drawn in a deep world");
		h.assertFalse(OreBodies.vanillaOres().containsValue(Mineral.ILMENITE),
			"no vanilla ore should be turned into ilmenite");

		long seed = 0x5EED0F0AEL;
		Body.Climate anywhere = (x, z) -> true;
		int bodies = 0, cells = 0, ores = 0;
		for (Formation formation : Formation.values()) {
			Spec s = formation.spec;
			if (s.mineral != Mineral.ILMENITE && s.accessory != Mineral.ILMENITE && s.halo != Mineral.ILMENITE
				&& s.cap != Mineral.ILMENITE || !OreBodies.drawnIn(s, bottom, top))
				continue;
			h.assertTrue(formation == Formation.ILMENITE_DEEP,
				formation + " should not put ilmenite in a world that reaches the Galleries");
			h.assertTrue(s.mode == Mode.HEIGHT && s.ceiling == ceiling, formation + " should be drawn no higher than y "
				+ ceiling + ", is drawn to " + s.ceiling);
			for (int i = -8; i < 8; i++)
				for (int k = -8; k < 8; k++)
					for (int j = 0; j < s.stack; j++, cells++) {
						Body body = Body.plan(formation, seed, i, j, k, anywhere);
						if (body == null)
							continue;
						bodies++;
						String which = formation + "'s body in cell " + i + ", " + j + ", " + k;
						h.assertTrue(body.maxV <= ceiling, which + " should lie wholly at y " + ceiling
							+ " or lower, reaches " + body.maxV);
						int highest = OreBodies.highest(body, top, false);
						h.assertTrue(highest <= ceiling, which + " is drawn up to y " + highest);
						int step = Math.max(1, (body.maxX - body.minX) / 24);
						for (int x = body.minX; x <= body.maxX; x += step)
							for (int z = body.minZ; z <= body.maxZ; z += step)
								for (int y = Math.max(body.minV, bottom); y <= highest; y++)
									if (body.at(x, y, z, y, Body.NO_DEPTH) != Body.NONE)
										ores++;
					}
		}
		h.assertTrue(cells > 0 && bodies >= cells / 3, "the Galleries' ilmenite seams should be in most cells, are in "
			+ bodies + " of " + cells);
		h.assertTrue(ores > 0, "the Galleries' seams should hold ilmenite between y " + bottom + " and " + ceiling);
		h.succeed();
	}
}
