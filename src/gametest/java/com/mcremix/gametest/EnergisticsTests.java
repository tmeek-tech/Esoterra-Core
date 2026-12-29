package com.mcremix.gametest;

import java.util.Collection;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.mcremix.McRemix;
import com.mcremix.energistics.Energistics;
import com.mcremix.moon.Meteorite;
import com.mcremix.moon.MoonTerrain;
import com.mcremix.moon.SkyStoneMeteorite;
import com.mcremix.moon.SkyStoneMeteorite.Part;
import com.mcremix.moon.SkyStoneMeteorite.Placed;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestGenerator;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestFunction;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Applied Energistics played alongside (0.165.0; Taran, 2026-12-29: "Can you add Applied Energistics to the modpack? Add
 * quests for it to the quest book, ponder scenes, and change recipes to fit Esoterra. Meteorites should be on the moon
 * only"). What a sky stone meteorite is made of is worked out without that mod, so it is checked in any game; the rest
 * ({@link EnergisticsChecks}) only with it: {@code ./gradlew runGameTestServer -Pae2}.
 */
@GameTestHolder(McRemix.ID)
@PrefixGameTestTemplate(false)
public class EnergisticsTests {

	@GameTestGenerator
	public static Collection<TestFunction> withAppliedEnergistics() {
		return Energistics.there() ? EnergisticsChecks.all() : List.of();
	}

	/** The craters whose middles lie within {@code reach} blocks of (0, 0), a square each way. */
	static List<MoonTerrain.Crater> craters(MoonTerrain terrain, int reach) {
		return terrain.craters(-reach, -reach, reach, reach).stream()
			.filter(c -> Math.abs(c.x()) < reach && Math.abs(c.z()) < reach).toList();
	}

	/**
	 * Three in ten of the big craters hold a sky stone meteorite, no other crater does, and one that does holds no iron one
	 * where that mod is about, and the same iron one as ever where it isn't. Each has its one cube, on its feet in the split
	 * with room to walk up to it, a budding block that never wears out, quartz enough to make a start with and crystals to
	 * pick, all of them growing out of something, and lies well inside its crater but for the pieces thrown out of it.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 100)
	public static void skyStoneMeteoritesLieInBigCraters(GameTestHelper h) {
		MoonTerrain terrain = new MoonTerrain(20261229L);
		int big = 0, held = 0, looked = 0, ironLost = 0;
		for (MoonTerrain.Crater crater : craters(terrain, 3000)) {
			boolean holds = SkyStoneMeteorite.holdsOne(crater);
			if (crater.radius() < 20 || crater.radius() > 48) {
				h.assertTrue(!holds, "only the big craters should hold one: " + crater);
				continue;
			}
			big++;
			if (!holds)
				continue;
			held++;
			if (Meteorite.in(terrain, crater) != null)
				ironLost++;
			if (looked++ < 60)
				check(h, terrain, crater);
		}
		h.assertTrue(big > 300, "there should be big craters enough to go by, are " + big);
		h.assertTrue(Math.abs(held - .3 * big) < 4 * Math.sqrt(.21 * big), held + " of " + big + " hold one, about 0.3 should");
		h.assertTrue(ironLost > 0, "some of those should have held an iron one");
		int alone = 0, beside = 0;
		List<MoonTerrain.Crater> near = craters(terrain, 1200);
		for (MoonTerrain.Crater crater : near)
			if (Meteorite.in(terrain, crater) != null) {
				alone++;
				if (!SkyStoneMeteorite.holdsOne(crater))
					beside++;
			}
		h.assertTrue(terrain.meteorites(near, -9999, -9999, 9999, 9999, false).size() == alone,
			"without that mod every iron meteorite should be where it was");
		h.assertTrue(terrain.meteorites(near, -9999, -9999, 9999, 9999, true).size() == beside && beside < alone,
			"with it, no crater should hold one of each");
		h.succeed();
	}

	private static void check(GameTestHelper h, MoonTerrain terrain, MoonTerrain.Crater crater) {
		SkyStoneMeteorite meteorite = SkyStoneMeteorite.in(terrain, crater);
		Map<Part, Integer> parts = new EnumMap<>(Part.class);
		Map<Long, Placed> at = new HashMap<>();
		double out = Math.hypot(meteorite.x - crater.x(), meteorite.z - crater.z());
		h.assertTrue(out < .4 * crater.radius(), "it should lie near the middle of its crater, lies " + out + " out in "
			+ crater);
		for (Placed block : meteorite.blocks()) {
			parts.merge(block.part(), 1, Integer::sum);
			at.put(BlockPos.asLong(block.x(), block.y(), block.z()), block);
			double far = Math.hypot(block.x() + .5 - meteorite.x, block.z() + .5 - meteorite.z);
			h.assertTrue(far <= meteorite.reach, "a block lies past its reach: " + block);
			if (block.part() != Part.ROCK && !block.part().grows())
				h.assertTrue(far < 12, "its crystals' blocks should be in it: " + block);
		}
		int quartz = sum(parts, Part.QUARTZ, Part.DAMAGED, Part.CHIPPED, Part.FLAWED, Part.FLAWLESS);
		int crystals = sum(parts, Part.SMALL_BUD, Part.MEDIUM_BUD, Part.LARGE_BUD, Part.CLUSTER);
		h.assertTrue(sum(parts, Part.CUBE) == 1, "one cube, not " + parts);
		h.assertTrue(sum(parts, Part.FLAWLESS) >= 1, "at least one block that never wears out: " + parts);
		h.assertTrue(quartz >= 12 && crystals >= 5 && sum(parts, Part.ROCK) >= 150, "too little of it: " + parts);
		// a player two blocks high gets to the cube from one side at least
		int cx = (int) Math.floor(meteorite.x), cy = (int) meteorite.y, cz = (int) Math.floor(meteorite.z), ways = 0;
		h.assertTrue(at.get(BlockPos.asLong(cx, cy, cz)).part() == Part.CUBE, "the cube stands in its middle");
		for (int[] d : new int[][] { { 1, 0 }, { -1, 0 }, { 0, 1 }, { 0, -1 } })
			if (open(at, cx + d[0], cy, cz + d[1]) && open(at, cx + d[0], cy + 1, cz + d[1])
				&& open(at, cx + 2 * d[0], cy, cz + 2 * d[1]) && open(at, cx + 2 * d[0], cy + 1, cz + 2 * d[1]))
				ways++;
		h.assertTrue(ways >= 1, "there should be a way in to the cube of " + crater);
		for (Placed block : at.values())
			if (block.part().grows()) {
				Placed on = at.get(BlockPos.asLong(block.x() - block.dx(), block.y() - block.dy(),
					block.z() - block.dz()));
				h.assertTrue(on != null && on.part() != Part.OPEN && !on.part().grows(), "a crystal grows out of nothing: " + block);
			}
	}

	/** Whether a player can stand in it: a crystal can be broken or walked round, rock can't. */
	private static boolean open(Map<Long, Placed> at, int x, int y, int z) {
		Placed there = at.get(BlockPos.asLong(x, y, z));
		return there == null || there.part() == Part.OPEN || there.part().grows();
	}

	private static int sum(Map<Part, Integer> parts, Part... of) {
		int sum = 0;
		for (Part part : of)
			sum += parts.getOrDefault(part, 0);
		return sum;
	}
}
