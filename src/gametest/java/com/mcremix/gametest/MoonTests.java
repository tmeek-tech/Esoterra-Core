package com.mcremix.gametest;

import static com.mcremix.gametest.GT.p;

import com.mcremix.McRemix;
import com.mcremix.moon.Moon;
import com.mojang.serialization.Lifecycle;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** The moon (0.46.0) as a dimension: one vanilla doesn't count as an experiment, where things fall slowly. */
@GameTestHolder(McRemix.ID)
@PrefixGameTestTemplate(false)
public class MoonTests {
	/** A world with the moon in it is made and opened without vanilla's experimental settings warning. */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 20)
	public static void theMoonIsNoExperiment(GameTestHelper h) {
		Registry<LevelStem> stems = h.getLevel().getServer().registryAccess().registryOrThrow(Registries.LEVEL_STEM);
		h.assertTrue(stems.containsKey(Moon.STEM), "the moon should be one of the world's dimensions");
		h.assertTrue(stems.lifecycle(stems.get(Moon.STEM)) == Lifecycle.stable(),
			"the moon shouldn't count as experimental: " + stems.lifecycle(stems.get(Moon.STEM)));
		h.assertTrue(stems.registryLifecycle() == Lifecycle.stable(),
			"a world with the moon in it shouldn't count as experimental: " + stems.registryLifecycle() + ", "
				+ stems.keySet());
		h.succeed();
	}

	/**
	 * A dropped item falls at a sixth of the speed on the moon. Each tick an item gains its gravity's pull and keeps 98%
	 * of its speed, so from rest its gravity is its speed over the sum of 0.98 to the power of each tick it has fallen.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 200)
	public static void thingsFallSlowlyOnTheMoon(GameTestHelper h) {
		ServerLevel overworld = h.getLevel();
		ServerLevel moon = overworld.getServer().getLevel(Moon.LEVEL);
		h.assertTrue(moon != null, "the moon should be there");
		BlockPos over = h.absolutePos(p(2, 12, 2));
		ChunkPos chunk = new ChunkPos(over);
		moon.getChunk(chunk.x, chunk.z);
		moon.setChunkForced(chunk.x, chunk.z, true);
		ItemEntity onMoon = dropped(moon, new Vec3(over.getX() + .5, moon.getMaxBuildHeight() - 16, over.getZ() + .5));
		ItemEntity onEarth = dropped(overworld, Vec3.atCenterOf(over));
		h.succeedWhen(() -> {
			h.assertTrue(onMoon.tickCount >= 8 && onEarth.tickCount >= 8, "both items should have fallen a while");
			double earth = gravity(onEarth), there = gravity(onMoon);
			moon.setChunkForced(chunk.x, chunk.z, false);
			onMoon.discard();
			onEarth.discard();
			h.assertTrue(Math.abs(earth - .04) < .002, "an item on Earth should fall as in vanilla: " + earth);
			h.assertTrue(Math.abs(there / earth - Moon.GRAVITY) < .01,
				"an item on the moon should fall at a sixth of Earth's gravity: " + there + " against " + earth);
		});
	}

	private static ItemEntity dropped(ServerLevel level, Vec3 at) {
		ItemEntity item = new ItemEntity(level, at.x, at.y, at.z, new ItemStack(Items.COBBLESTONE));
		item.setDeltaMovement(Vec3.ZERO);
		item.setNeverPickUp();
		item.setUnlimitedLifetime();
		level.addFreshEntity(item);
		return item;
	}

	/** The gravity an item fallen from rest must have had to be falling as fast as it is. */
	private static double gravity(ItemEntity item) {
		double kept = 0, share = 1;
		for (int tick = 0; tick < item.tickCount; tick++) {
			share *= .98;
			kept += share;
		}
		return -item.getDeltaMovement().y / kept;
	}
}
