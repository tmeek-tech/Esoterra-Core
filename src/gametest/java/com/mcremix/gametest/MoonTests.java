package com.mcremix.gametest;

import static com.mcremix.gametest.GT.p;

import java.util.ArrayList;
import java.util.List;

import com.mcremix.McRemix;
import com.mcremix.moon.Moon;
import com.mcremix.moon.MoonBiomeSource;
import com.mcremix.moon.MoonChunkGenerator;
import com.mcremix.moon.MoonTerrain;
import com.mojang.serialization.Lifecycle;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.ThrownPotion;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * The moon (0.46.0) as a dimension: one vanilla doesn't count as an experiment, where things fall slowly, with its
 * biomes where its ground has them.
 */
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
	 * A dropped item and a thrown potion fall at a sixth of the speed on the moon. Each tick an item gains its gravity's
	 * pull and then keeps 98% of its speed, and a thrown thing keeps 99% and then gains its pull, so from rest either's
	 * gravity is its speed over the sum of what it has kept of each tick's pull. A potion has a gravity of its own.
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
		// both in the one chunk kept loaded
		Vec3 high = new Vec3(chunk.getMinBlockX() + 4.5, moon.getMaxBuildHeight() - 16, chunk.getMinBlockZ() + 8.5);
		ItemEntity onMoon = dropped(moon, high);
		ItemEntity onEarth = dropped(overworld, Vec3.atCenterOf(over));
		ThrownPotion thrownOnMoon = thrown(moon, high.add(8, 0, 0));
		ThrownPotion thrownOnEarth = thrown(overworld, Vec3.atCenterOf(over).add(3, 0, 0));
		List<Entity> all = List.of(onMoon, onEarth, thrownOnMoon, thrownOnEarth);
		h.succeedWhen(() -> {
			for (Entity entity : all)
				h.assertTrue(entity.tickCount >= 8, "everything should have fallen a while: " + entity);
			double earth = gravity(onEarth, .98, false), there = gravity(onMoon, .98, false);
			double potionEarth = gravity(thrownOnEarth, .99, true), potionThere = gravity(thrownOnMoon, .99, true);
			moon.setChunkForced(chunk.x, chunk.z, false);
			all.forEach(Entity::discard);
			h.assertTrue(Math.abs(earth - .04) < .002, "an item on Earth should fall as in vanilla: " + earth);
			h.assertTrue(Math.abs(there / earth - Moon.GRAVITY) < .01,
				"an item on the moon should fall at a sixth of Earth's gravity: " + there + " against " + earth);
			h.assertTrue(Math.abs(potionEarth - .05) < .002, "a potion on Earth should fall as in vanilla: " + potionEarth);
			h.assertTrue(Math.abs(potionThere / potionEarth - Moon.GRAVITY) < .01,
				"a potion on the moon should fall at a sixth of Earth's gravity: " + potionThere + " against " + potionEarth);
		});
	}

	/**
	 * Far out where nothing is made yet, the moon's biome source answers from the world's own terrain, as /locate asks
	 * it: before anything here asks the generator for that terrain, which would tell the source its seed.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 20)
	public static void moonBiomesFollowItsGround(GameTestHelper h) {
		ServerLevel moon = h.getLevel().getServer().getLevel(Moon.LEVEL);
		h.assertTrue(moon != null, "the moon should be there");
		MoonChunkGenerator generator = (MoonChunkGenerator) moon.getChunkSource().getGenerator();
		MoonBiomeSource source = (MoonBiomeSource) generator.getBiomeSource();
		RandomState random = moon.getChunkSource().randomState();
		List<Holder<Biome>> said = new ArrayList<>();
		for (int i = 0; i < 64; i++)
			said.add(source.getNoiseBiome(quart(400_000 + i * 600), 0, quart(-300_000 + i * 900), random.sampler()));
		MoonTerrain terrain = generator.terrain(random);
		int plains = 0;
		for (int i = 0; i < 64; i++) {
			Holder<Biome> ground = source.biomeAt(terrain, quart(400_000 + i * 600), quart(-300_000 + i * 900));
			h.assertTrue(said.get(i).equals(ground), "the biome at sample " + i + " should be the ground's: "
				+ said.get(i).unwrapKey() + ", not " + ground.unwrapKey());
			if (ground.unwrapKey().map(key -> key.location().getPath().contains("mare")).orElse(false))
				plains++;
		}
		h.assertTrue(plains > 0 && plains < 64, "the samples should take in both biomes: " + plains + " of 64 plains");
		h.succeed();
	}

	private static int quart(int block) {
		return QuartPos.fromBlock(block);
	}

	private static ItemEntity dropped(ServerLevel level, Vec3 at) {
		ItemEntity item = new ItemEntity(level, at.x, at.y, at.z, new ItemStack(Items.COBBLESTONE));
		item.setDeltaMovement(Vec3.ZERO);
		item.setNeverPickUp();
		item.setUnlimitedLifetime();
		level.addFreshEntity(item);
		return item;
	}

	private static ThrownPotion thrown(ServerLevel level, Vec3 at) {
		ThrownPotion potion = new ThrownPotion(level, at.x, at.y, at.z);
		potion.setItem(new ItemStack(Items.SPLASH_POTION));
		potion.setDeltaMovement(Vec3.ZERO);
		level.addFreshEntity(potion);
		return potion;
	}

	/**
	 * The gravity something fallen from rest must have had to be falling as fast as it is, keeping {@code drag} of its
	 * speed each tick, before its pull is added ({@code dragFirst}) or after.
	 */
	private static double gravity(Entity entity, double drag, boolean dragFirst) {
		double kept = 0, share = dragFirst ? 1 / drag : 1;
		for (int tick = 0; tick < entity.tickCount; tick++) {
			share *= drag;
			kept += share;
		}
		return -entity.getDeltaMovement().y / kept;
	}
}
