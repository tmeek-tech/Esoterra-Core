package com.mcremix.village;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;

import javax.annotation.Nullable;

import com.mcremix.McRemix;
import com.mcremix.config.RemixConfig;
import com.mcremix.mixin.SinglePoolElementAccessor;

import it.unimi.dsi.fastutil.longs.LongSet;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.monster.ZombieVillager;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.biome.MobSpawnSettings.SpawnerData;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.pools.SinglePoolElement;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * The dead walk their village (0.43.0, Taran's ask: ruined villages always spawn zombie villagers at night), a few at a
 * time (0.86.0, Taran: "Abandoned villages spawn too many zombie villagers"). Anywhere in a village, a zombie or husk
 * that would spawn is a zombie villager instead, as likely but alone, as zombie villagers always come, until the village
 * has {@code zombieVillagersPerRuin} (3) of them about. Then its zombies and husks come as plain zombies and husks, and
 * no zombie villager spawns in it at all, not even the odd one the biome spawns anywhere, until one of those is gone:
 * burnt up at dawn, killed, cured, wandered off or despawned. Skeletons, spiders and creepers come as they always do.
 * It is vanilla's own spawning, as a witch hut gets its witches: monsters need the dark, so it happens at night or under
 * what is left of a roof, a ruin lit up stays clear, and difficulty and mob caps work as ever. A zombie villager takes
 * its kind from the biome, so a desert village's are desert villagers.
 * <p>
 * Before 0.86.0 every zombie and husk entry became a zombie villager one in groups as big (four), with no limit, so a
 * ruin after dark was as full of zombie villagers as a field is of zombies.
 * <p>
 * A village is any structure built of jigsaw pieces from templates under {@code village/}, the same ones that generate
 * as ruins ({@link RuinProcessor#forTemplate}), and anywhere in it is anywhere inside the box round all its pieces. Its
 * zombie villagers about are those in that box or within {@link #ROAM} blocks of it, whatever brought them there.
 * {@code zombieVillagersInRuins} in the server config switches it off.
 */
@Mod.EventBusSubscriber(modid = McRemix.ID)
public final class RuinSpawns {
	/**
	 * How far round a village's pieces, across and up or down, a zombie villager still counts as one of its own: one
	 * chasing someone out to the fields, or standing on a roof, is still about.
	 */
	public static final int ROAM = 16, ROAM_UP = 8;
	/**
	 * The zombie villager entry that takes the place of a zombie or husk entry, by weight: always the same object for
	 * the same weight, since a spawn is checked against the list where it lands by identity.
	 */
	private static final Map<Integer, SpawnerData> VILLAGERS = new ConcurrentHashMap<>();
	/**
	 * Whether each structure is a village, from the first of its starts looked at (a world's structures are its
	 * registry's, so weakly held: a server started again has new ones).
	 */
	private static final Map<Structure, Boolean> VILLAGE_STRUCTURES = Collections.synchronizedMap(new WeakHashMap<>());
	/** Each village's box round its pieces, by its start, while the start is loaded. */
	private static final Map<StructureStart, BoundingBox> BOXES = Collections.synchronizedMap(new WeakHashMap<>());
	/**
	 * Each village's zombie villagers about as last counted, by its start: the game time it was counted at, what
	 * {@link #comings} was then, and the count. The spawner asks many times a tick, so a village is counted once a tick,
	 * and again only if a zombie villager has come or gone since (one spawned that tick).
	 */
	private static final Map<StructureStart, long[]> COUNTED = Collections.synchronizedMap(new WeakHashMap<>());
	/** How many times a zombie villager has joined or left a world while the game ran: spawned, loaded, turned, killed. */
	private static int comings;

	private RuinSpawns() {}

	@SubscribeEvent
	public static void onPotentialSpawns(LevelEvent.PotentialSpawns event) {
		if (event.getMobCategory() != MobCategory.MONSTER || !(event.getLevel() instanceof ServerLevel level)
			|| !RemixConfig.get(RemixConfig.ZOMBIE_VILLAGERS_IN_RUINS))
			return;
		List<SpawnerData> zombies = new ArrayList<>(), villagers = new ArrayList<>();
		for (SpawnerData data : event.getSpawnerDataList())
			if (data.type == EntityType.ZOMBIE || data.type == EntityType.HUSK)
				zombies.add(data);
			else if (data.type == EntityType.ZOMBIE_VILLAGER)
				villagers.add(data);
		if (zombies.isEmpty() && villagers.isEmpty())
			return;
		StructureStart ruin = ruinAt(level, event.getPos());
		if (ruin == null)
			return;
		if (zombieVillagersAbout(level, ruin) >= RemixConfig.get(RemixConfig.ZOMBIE_VILLAGERS_PER_RUIN)) {
			// its few are about: not even the odd one the biome spawns anywhere
			villagers.forEach(event::removeSpawnerData);
			return;
		}
		for (SpawnerData zombie : zombies) {
			event.removeSpawnerData(zombie);
			event.addSpawnerData(villager(zombie));
		}
	}

	@SubscribeEvent
	public static void onJoin(EntityJoinLevelEvent event) {
		if (event.getEntity() instanceof ZombieVillager && !event.getLevel().isClientSide())
			comings++;
	}

	@SubscribeEvent
	public static void onLeave(EntityLeaveLevelEvent event) {
		if (event.getEntity() instanceof ZombieVillager && !event.getLevel().isClientSide())
			comings++;
	}

	/** A zombie villager entry as likely as a zombie or husk one, coming alone. */
	static SpawnerData villager(SpawnerData zombie) {
		return VILLAGERS.computeIfAbsent(zombie.getWeight().asInt(),
			weight -> new SpawnerData(EntityType.ZOMBIE_VILLAGER, weight, 1, 1));
	}

	/**
	 * How many zombie villagers a village has about, living ones in the box round its pieces or within {@link #ROAM}
	 * of it, counted up to the most it can have (more never matters).
	 */
	public static int zombieVillagersAbout(ServerLevel level, StructureStart village) {
		long now = level.getGameTime();
		long[] last = COUNTED.get(village);
		if (last != null && last[0] == now && last[1] == comings)
			return (int) last[2];
		AABB around = AABB.of(BOXES.computeIfAbsent(village, RuinSpawns::pieces)).inflate(ROAM, ROAM_UP, ROAM);
		List<ZombieVillager> found = new ArrayList<>();
		level.getEntities(EntityTypeTest.forClass(ZombieVillager.class), around, LivingEntity::isAlive, found,
			RemixConfig.get(RemixConfig.ZOMBIE_VILLAGERS_PER_RUIN));
		COUNTED.put(village, new long[] { now, comings, found.size() });
		return found.size();
	}

	/** Whether a position is in a village: inside the box round all of a village's pieces. */
	public static boolean inRuin(ServerLevel level, BlockPos pos) {
		return ruinAt(level, pos) != null;
	}

	/**
	 * The village a position is in, inside the box round all its pieces, or null. The natural spawner asks this at
	 * every try, so a structure found not to be a village (a mineshaft, a stronghold) is never loaded again to ask, as
	 * vanilla loads only the structures that have spawns of their own, and each village's box is worked out once.
	 */
	@Nullable
	public static StructureStart ruinAt(ServerLevel level, BlockPos pos) {
		StructureManager structures = level.structureManager();
		for (Map.Entry<Structure, LongSet> entry : structures.getAllStructuresAt(pos).entrySet()) {
			Structure structure = entry.getKey();
			if (Boolean.FALSE.equals(VILLAGE_STRUCTURES.get(structure)))
				continue;
			StructureStart[] found = { null };
			structures.fillStartsForStructure(structure, entry.getValue(), start -> {
				if (found[0] == null && VILLAGE_STRUCTURES.computeIfAbsent(structure, key -> village(start))
					&& start.getBoundingBox().isInside(pos) && BOXES.computeIfAbsent(start, RuinSpawns::pieces).isInside(pos))
					found[0] = start;
			});
			if (found[0] != null)
				return found[0];
		}
		return null;
	}

	/** Whether a structure is a village: one of its pieces comes from a template under {@code village/}. */
	static boolean village(StructureStart start) {
		for (StructurePiece piece : start.getPieces())
			if (piece instanceof PoolElementStructurePiece pool && pool.getElement() instanceof SinglePoolElement single
				&& RuinProcessor.forTemplate(((SinglePoolElementAccessor) single).esoterra_core$template()) != null)
				return true;
		return false;
	}

	/**
	 * The box round all a structure's pieces. Not its own bounding box, which a village's terrain adaptation widens by
	 * twelve blocks every way, caves below included.
	 */
	static BoundingBox pieces(StructureStart start) {
		List<StructurePiece> pieces = start.getPieces();
		BoundingBox box = pieces.get(0).getBoundingBox();
		int x0 = box.minX(), y0 = box.minY(), z0 = box.minZ(), x1 = box.maxX(), y1 = box.maxY(), z1 = box.maxZ();
		for (StructurePiece piece : pieces) {
			BoundingBox b = piece.getBoundingBox();
			x0 = Math.min(x0, b.minX());
			y0 = Math.min(y0, b.minY());
			z0 = Math.min(z0, b.minZ());
			x1 = Math.max(x1, b.maxX());
			y1 = Math.max(y1, b.maxY());
			z1 = Math.max(z1, b.maxZ());
		}
		return new BoundingBox(x0, y0, z0, x1, y1, z1);
	}
}
