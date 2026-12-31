package com.mcremix.ores;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

import com.mcremix.McRemix;
import com.mcremix.gametest.GT;
import com.mcremix.ores.Formation.Mode;
import com.mcremix.ores.Formation.Pattern;
import com.mcremix.ores.Formation.Spec;
import com.mcremix.registry.ModOres;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Ore bodies where a hillside, a cliff or a cave's mouth cuts them open (0.163.0; Taran, 2026-12-28: refine "the way
 * Core's ores look when exposed to the surface"): how near the open air a block is, what a body shows there, and the lean
 * look of the ores at its edges.
 */
@GameTestHolder(McRemix.ID)
@PrefixGameTestTemplate(false)
public class OutcropTests {
	/** A batch of their own, so that they move no other test on the test grid ({@link NetherQuartzTests#BATCH}). */
	static final String BATCH = "outcrops";
	private static final long SEED = 0x5EED0F0AEL;
	private static final Body.Climate ANYWHERE = (x, z) -> true;

	/** The first bodies planned along a row of a formation's cells, {@code count} of them. */
	private static void bodies(GameTestHelper h, Formation formation, int count, Consumer<Body> each) {
		int found = 0;
		for (int i = 0; i < 60 && found < count; i++) {
			Body body = Body.plan(formation, SEED, i, 0, 3, ANYWHERE);
			if (body == null)
				continue;
			found++;
			each.accept(body);
		}
		h.assertTrue(found == count, formation + " should have bodies in some of 60 cells, found " + found);
	}

	/** A block's way out to the open air is the shortest there is to a side; under flat ground there is none. */
	@GameTest(template = GT.PLATFORM, batch = BATCH)
	public static void aBlocksWayOutIsTheShortestToASide(GameTestHelper h) {
		Land.Ground rough = (x, z) -> 60 + (int) Math.floor(9 * Hash.noise(SEED, x, z, 6));
		Land land = new Land(rough, -32, 48);
		int[] seen = new int[Land.MARGIN + 1];
		for (int x = -32; x < -16; x++)
			for (int z = 48; z < 64; z++)
				for (int y = 40; y <= rough.top(x, z); y++) {
					int out = y == rough.top(x, z) ? 0 : Land.MARGIN;
					for (int dx = -Land.MARGIN; dx <= Land.MARGIN; dx++)
						for (int dz = -Land.MARGIN; dz <= Land.MARGIN; dz++)
							if (rough.top(x + dx, z + dz) < y)
								out = Math.min(out, Math.abs(dx) + Math.abs(dz) - 1);
					seen[out]++;
					int cover = land.cover(x, y, z);
					h.assertTrue(cover == (out < Land.MARGIN ? out : Land.DEEP),
						"the way out from " + x + ", " + y + ", " + z + " should be through " + out + " blocks, is " + cover);
					h.assertTrue(cover == Land.DEEP || land.open(x, y, z),
						x + ", " + y + ", " + z + " should lie over the height nothing shows under, " + land.floor());
				}
		for (int count : seen)
			h.assertTrue(count > 0, "the rough ground should have blocks of every cover");
		Land flat = new Land((x, z) -> 60, 0, 0);
		for (int y = 0; y < 60; y++)
			h.assertTrue(flat.cover(7, y, 7) == Land.DEEP, "nothing should show under flat ground, " + y + " does");
		h.assertTrue(!flat.face(7, 7), "flat ground is no hillside");
		h.succeed();
	}

	/**
	 * The walls of a cave show near where it opens, by the lowest ground round about, so at the foot of a tall cliff too;
	 * the walls of a cave far under the ground, or far inside a mountain, do not count.
	 */
	@GameTest(template = GT.PLATFORM, batch = BATCH)
	public static void cavesShowTheirWallsAtTheirMouths(GameTestHelper h) {
		// a cliff 40 blocks high along x = 0 with a tunnel straight into it at its foot, and a cave far under all of it
		Land.Ground cliff = new Land.Ground() {
			@Override
			public int top(int x, int z) {
				return x < 0 ? 64 : 104;
			}

			@Override
			public boolean solid(int x, int y, int z) {
				boolean tunnel = y >= 65 && y <= 67 && z >= 6 && z <= 9, deep = y >= 20 && y <= 24;
				return y <= top(x, z) && !tunnel && !deep;
			}
		};
		Land mouth = new Land(cliff, 0, 0), inside = new Land(cliff, 32, 0);
		h.assertTrue(mouth.cover(5, 64, 7) == 0 && mouth.cover(5, 68, 7) == 0 && mouth.cover(5, 66, 5) == 0
			&& mouth.cover(5, 66, 10) == 0, "the floor, the roof and the walls of a cave's mouth should show");
		h.assertTrue(mouth.cover(5, 70, 7) == Land.DEEP, "the rock behind them should not");
		h.assertTrue(inside.cover(37, 66, 5) == Land.DEEP, "the same tunnel's walls deep in the mountain should not show");
		h.assertTrue(mouth.cover(5, 25, 7) == Land.DEEP, "nor should a cave's far under the ground");
		h.succeed();
	}

	/**
	 * A coal seam runs on round a steep hillside in one line, across its treads as down its steps, where until 0.163.0 it
	 * came out only in steps two blocks high or more; thin where it lies on a tread; and none of the fire clay under it
	 * shows, which lay along it in cream-coloured blocks.
	 */
	@GameTest(template = GT.PLATFORM, batch = BATCH, timeoutTicks = 400)
	public static void aSeamRunsOnRoundAHillside(GameTestHelper h) {
		bodies(h, Formation.COAL, 3, body -> {
			// a slope of a block up for each block in, in folds, through the body's middle
			Land.Ground slope = (x, z) -> (int) Math.floor(body.cv + body.cz - z + 4 * Math.sin(x / 9.0));
			int slices = 0, shown = 0, treads = 0;
			int from = (int) body.cx - 12, to = (int) body.cx + 12;
			Set<Integer> with = new HashSet<>();
			for (int x0 = from & ~15; x0 <= to; x0 += 16)
				for (int z0 = body.minZ & ~15; z0 <= body.maxZ; z0 += 16) {
					Land land = new Land(slope, x0, z0);
					for (int x = Math.max(x0, from); x <= Math.min(x0 + 15, to); x++)
						for (int z = z0; z < z0 + 16; z++) {
							int top = land.top(x, z), highest = OreBodies.highest(body, top, land.face(x, z));
							for (int y = body.minV; y <= highest; y++) {
								int what = body.at(x, y, z, y, top - y, land::cover);
								if (land.cover(x, y, z) != 0)
									continue;
								h.assertTrue(what != Body.UNDERCLAY, "fire clay should not show at " + x + ", " + y + ", " + z);
								if (what == Body.NONE)
									continue;
								shown++;
								with.add(x);
								if (y == top) {
									treads++;
									h.assertTrue(what == (Body.MAIN | Body.LEAN), "coal should lie thin on a tread, not " + what);
								}
							}
						}
				}
			slices = to - from + 1;
			h.assertTrue(with.size() == slices, "a seam should show all along a hillside, not in " + with.size() + " of "
				+ slices + " columns of it");
			h.assertTrue(treads > shown / 4, "and on its treads: on " + treads + " of " + shown + " blocks");
		});
		h.succeed();
	}

	/**
	 * In the open an ore gathers in patches: about as much of it as deep in the rock, hardly a block of it on its own, and
	 * lean where a patch gives out, so that few rich blocks lie against bare rock.
	 */
	@GameTest(template = GT.PLATFORM, batch = BATCH, timeoutTicks = 800)
	public static void oresGatherInPatchesInTheOpen(GameTestHelper h) {
		for (Formation formation : Formation.values()) {
			Spec s = formation.spec;
			if (s.pattern == Pattern.SOLID || s.pattern == Pattern.SCATTER || s.mineral.hidden())
				continue;
			int[] deep = new int[3], open = new int[3];
			bodies(h, formation, 3, body -> {
				count(body, Body.BURIED, deep);
				count(body, (x, y, z) -> 1, open);
			});
			double amount = open[0] / (double) deep[0], alone = open[1] / (double) open[0];
			h.assertTrue(amount > 0.75 && amount < 1.3, formation + " should show about as much ore in the open as there is"
				+ " deep in the rock, shows " + amount + " times as much");
			h.assertTrue(alone < 0.02, formation + " should show in patches: " + alone + " of its ore stands alone in the open, "
				+ deep[1] / (double) deep[0] + " deep in the rock");
			h.assertTrue(deep[2] == 0 && open[2] > open[0] / 10, formation + " should be lean here and there in the open, "
				+ open[2] + " of " + open[0] + ", and never deep in the rock, " + deep[2]);
		}
		h.succeed();
	}

	/** Adds to {@code counts} how many blocks of a body are ore, how many of those touch no other, and how many are lean. */
	private static void count(Body body, Body.Cover cover, int[] counts) {
		int wx = body.maxX - body.minX + 3, wz = body.maxZ - body.minZ + 3, wy = body.maxV - body.minV + 3;
		boolean[] ore = new boolean[wx * wy * wz];
		boolean byDepth = body.spec.mode == Mode.DEPTH;
		for (int x = body.minX; x <= body.maxX; x++)
			for (int z = body.minZ; z <= body.maxZ; z++)
				for (int v = body.minV; body.reaches(x, z) && v <= body.maxV; v++) {
					int what = body.at(x, byDepth ? 60 - v : v, z, v, byDepth ? v : 60, cover), kind = what & ~Body.LEAN;
					if (kind == Body.NONE || kind == Body.ROCK || kind == Body.RIM || kind == Body.HOLLOW)
						continue;
					counts[0]++;
					if (what != kind)
						counts[2]++;
					ore[x - body.minX + 1 + wx * (z - body.minZ + 1 + wz * (v - body.minV + 1))] = true;
				}
		for (int at = 0; at < ore.length; at++) {
			if (!ore[at])
				continue;
			int beside = -1;
			for (int dx = -1; dx <= 1; dx++)
				for (int dz = -wx; dz <= wx; dz += wx)
					for (int dy = -wx * wz; dy <= wx * wz; dy += wx * wz)
						if (ore[at + dx + dz + dy])
							beside++;
			if (beside == 0)
				counts[1]++;
		}
	}

	/**
	 * Bauxite in a bank is one bed from right under the turf down, not squares of it in the earth, thin for its first
	 * block; a marble lens has a rim of diorite where it shows in stone, and other rock comes up to it as it is.
	 */
	@GameTest(template = GT.PLATFORM, batch = BATCH, timeoutTicks = 400)
	public static void bauxiteAndMarbleMeetTheLandSoftly(GameTestHelper h) {
		bodies(h, Formation.BAUXITE, 2, body -> {
			int beds = 0;
			for (int x = body.minX; x <= body.maxX; x += 2)
				for (int z = body.minZ; z <= body.maxZ; z += 2) {
					boolean last = false;
					for (int v = 0; v <= body.maxV + 2; v++) {
						int what = body.at(x, 60 - v, z, v, v, (p, q, r) -> 0);
						boolean here = what != Body.NONE;
						h.assertTrue(!here || v == 1 || last,
							"bauxite should hang down from the turf, not start " + v + " blocks under the ground's top block");
						h.assertTrue(what != Body.MAIN || v >= 2, "bauxite should be thin right under the turf");
						last = here;
						if (here && v == 1)
							beds++;
					}
				}
			h.assertTrue(beds > 50, "a bank should show the bed from right under its turf, in " + beds + " columns");
		});
		BlockState stone = Blocks.STONE.defaultBlockState();
		bodies(h, Formation.LAPIS, 2, body -> {
			int rim = 0, inside = 0;
			for (int x = body.minX; x <= body.maxX; x++)
				for (int z = body.minZ; z <= body.maxZ; z++)
					for (int y = body.minV; y <= body.maxV; y++) {
						int deep = body.at(x, y, z, y, 60), open = body.at(x, y, z, y, 60, (p, q, r) -> 0);
						h.assertTrue((deep == Body.NONE) == (open == Body.NONE), "the lens should be the same size in the open");
						h.assertTrue(deep != Body.RIM, "a lens should have no rim deep in the rock");
						if (open == Body.RIM)
							rim++;
						else if (open != Body.NONE)
							inside++;
					}
			h.assertTrue(rim > inside / 10 && rim < inside, "a lens should have a thin rim in the open, " + rim + " blocks round "
				+ inside);
			h.assertTrue(body.place(Body.RIM, stone).is(Blocks.DIORITE), "its rim in stone should be diorite");
			h.assertTrue(body.place(Body.RIM, Blocks.GRANITE.defaultBlockState()) == null, "and other rock as it is");
		});
		h.succeed();
	}

	/**
	 * A lean ore is the same ore: it drops what the rich one does, comes up with Silk Touch as a block that is set down
	 * rich, and is what world generation makes of the rock; the ores a hillside never cuts open have no lean look.
	 */
	@GameTest(template = GT.PLATFORM, batch = BATCH)
	public static void aLeanOreIsTheSameOre(GameTestHelper h) {
		for (Mineral mineral : Mineral.values())
			for (Host host : mineral.hosts) {
				BlockState rich = Rocks.ore(mineral, host), lean = OreBlock.lean(rich);
				h.assertTrue((lean != rich) == mineral.outcrops(), rich + (mineral.outcrops() ? " should" : " should not")
					+ " have a lean look");
				h.assertTrue(lean.is(rich.getBlock()) && rich == ModOres.ore(mineral, host).defaultBlockState(),
					"an ore should be rich unless told: " + rich);
			}
		Body seam = Body.plan(Formation.COAL, SEED, first(Formation.COAL), 0, 3, ANYWHERE);
		BlockState lean = seam.place(Body.MAIN | Body.LEAN, Blocks.SANDSTONE.defaultBlockState());
		h.assertTrue(lean == OreBlock.lean(Rocks.ore(Mineral.COAL, Host.SANDSTONE)) && lean.getValue(OreBlock.LEAN),
			"a thin seam in sandstone should be lean coal in sandstone, is " + lean);
		h.assertTrue(seam.place(Body.MAIN | Body.LEAN, Blocks.AIR.defaultBlockState()) == null, "and nothing in air");
		BlockPos pos = new BlockPos(4, 2, 4);
		for (Block ore : List.of(ModOres.ore(Mineral.COAL, Host.STONE), ModOres.BAUXITE_ORE.get())) {
			h.setBlock(pos, OreBlock.lean(ore.defaultBlockState()));
			List<ItemStack> drops = GT.breakWith(h, pos, new ItemStack(Items.IRON_PICKAXE));
			h.assertTrue(drops.stream().anyMatch(d -> d.is(ore == ModOres.BAUXITE_ORE.get()
				? com.mcremix.registry.ModItems.BAUXITE.get() : Items.COAL)), "a lean " + ore + " should drop its mineral, drops " + drops);
		}
		h.succeed();
	}

	private static int first(Formation formation) {
		int i = 0;
		while (Body.plan(formation, SEED, i, 0, 3, ANYWHERE) == null)
			i++;
		return i;
	}
}
