package com.mcremix.client.uv;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.mcremix.registry.ModTags;
import com.mcremix.uv.UvLight;
import com.mojang.blaze3d.vertex.PoseStack;

import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectIterator;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkStatus;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * What gives off ultraviolet by itself, all round it (0.161.0): the blocks of {@code #esoterra_core:gives_ultraviolet}, a
 * glowing mushroom of Esoterra: Depths' above all, where they stand and in a hand. They are only blocks, with nothing of
 * their own to draw by, so those near are looked for a section of the world at a time, and what the ones of a section light
 * between them is found together ({@link UvBeam#scanRound}), again when a block there changes and now and then besides.
 */
final class UvBlooms {
	/** How many sections of 16 blocks off they are looked for, and over how many ticks all of those are gone through. */
	private static final int SECTIONS = 3, ROUND = 10;
	/** Ticks between looks at what a section's light up, unless something there changed. */
	private static final int LOOK_AGAIN = 60;
	/** How far off their light starts to fade from sight, and has gone. */
	private static final double FADES = 34, GONE = 46;
	/** How strongly one in a hand shines, next to one that stands. */
	private static final float CARRIED = 0.85f;

	private static final Long2ObjectMap<Grove> GROVES = new Long2ObjectOpenHashMap<>();
	private static final Map<UUID, Carried> CARRIED_BY = new HashMap<>();

	/** All that stand in one section, and what they light. */
	private static final class Grove {
		List<Vec3> lights = List.of();
		final UvBeam beam = new UvBeam();
		Vec3 middle = Vec3.ZERO;
		/** What all of them together can light. */
		AABB reaches = new AABB(BlockPos.ZERO);
		/** The game time it was last looked round at, and whether it has to be again. */
		long looked;
		boolean stale;
	}

	private static final class Carried {
		final UvBeam beam = new UvBeam();
		Vec3 at = Vec3.ZERO;
		boolean on;
	}

	private UvBlooms() {}

	static void tick(Minecraft mc, ClientLevel level) {
		Vec3 eye = mc.gameRenderer.getMainCamera().getPosition();
		long now = level.getGameTime();
		find(level, SectionPos.of(BlockPos.containing(eye)), Math.floorMod(now, ROUND));
		for (ObjectIterator<Long2ObjectMap.Entry<Grove>> it = GROVES.long2ObjectEntrySet().iterator(); it.hasNext();) {
			Long2ObjectMap.Entry<Grove> entry = it.next();
			Grove grove = entry.getValue();
			if (grove.lights.isEmpty()) {
				grove.beam.fade(level);
				if (grove.beam.isEmpty())
					it.remove();
			} else if (grove.middle.distanceToSqr(eye) < GONE * GONE) {
				boolean asks = (entry.getLongKey() + now) % 4 == 0;
				if (grove.stale || now - grove.looked >= LOOK_AGAIN || now < grove.looked || asks && !grove.beam.stillThere(level)) {
					grove.stale = false;
					// not every section's in the same tick from then on
					grove.looked = now - (entry.getLongKey() & 15);
					List<Vec3> lights = withNeighbours(entry.getLongKey(), grove);
					grove.beam.scanRound(level, lights, grove.lights.size(), UvLight.ROUND_REACH, 1);
					grove.beam.settle();
				}
			}
		}
		carry(mc, level, eye);
	}

	/** Goes through a tenth of the sections round about, for blocks that give off ultraviolet. */
	private static void find(ClientLevel level, SectionPos at, int turn) {
		for (int x = -SECTIONS; x <= SECTIONS; x++)
			for (int z = -SECTIONS; z <= SECTIONS; z++) {
				if (Math.floorMod(x + at.x() + 3 * (z + at.z()), ROUND) != turn)
					continue;
				if (!(level.getChunk(at.x() + x, at.z() + z, ChunkStatus.FULL, false) instanceof LevelChunk chunk))
					continue;
				for (int y = -SECTIONS; y <= SECTIONS; y++) {
					int index = level.getSectionIndexFromSectionY(at.y() + y);
					if (index < 0 || index >= chunk.getSectionsCount())
						continue;
					LevelChunkSection section = chunk.getSection(index);
					long key = SectionPos.asLong(at.x() + x, at.y() + y, at.z() + z);
					boolean some = !section.hasOnlyAir() && section.maybeHas(UvBlooms::shines);
					if (some || GROVES.containsKey(key))
						take(key, some ? shining(section, SectionPos.of(key)) : List.of());
				}
			}
		// those left behind
		GROVES.long2ObjectEntrySet().removeIf(entry -> Math.max(Math.abs(SectionPos.x(entry.getLongKey()) - at.x()),
			Math.max(Math.abs(SectionPos.y(entry.getLongKey()) - at.y()), Math.abs(SectionPos.z(entry.getLongKey()) - at.z()))) > SECTIONS);
	}

	private static boolean shines(BlockState state) {
		return state.is(ModTags.Blocks.GIVES_ULTRAVIOLET);
	}

	private static List<Vec3> shining(LevelChunkSection section, SectionPos at) {
		List<Vec3> lights = new ArrayList<>();
		// most blocks are the same as the one before
		BlockState last = null;
		boolean shines = false;
		for (int y = 0; y < 16; y++)
			for (int z = 0; z < 16; z++)
				for (int x = 0; x < 16; x++) {
					BlockState state = section.getBlockState(x, y, z);
					if (state != last)
						shines = shines(last = state);
					if (shines)
						lights.add(new Vec3(at.minBlockX() + x + 0.5, at.minBlockY() + y + 0.5, at.minBlockZ() + z + 0.5));
				}
		return lights;
	}

	private static void take(long key, List<Vec3> lights) {
		Grove grove = GROVES.get(key);
		if (grove == null) {
			if (lights.isEmpty())
				return;
			GROVES.put(key, grove = new Grove());
		}
		if (grove.lights.equals(lights))
			return;
		grove.lights = lights;
		grove.stale = true;
		if (!lights.isEmpty()) {
			Vec3 sum = Vec3.ZERO;
			AABB all = new AABB(lights.get(0), lights.get(0));
			for (Vec3 light : lights) {
				sum = sum.add(light);
				all = all.minmax(new AABB(light, light));
			}
			grove.middle = sum.scale(1.0 / lights.size());
			grove.reaches = all.inflate(UvLight.ROUND_REACH + 2);
		}
		// what stands across the section's edge shares the blocks between
		around(key, near -> near.stale = true);
	}

	private static void around(long key, java.util.function.Consumer<Grove> each) {
		for (int x = -1; x <= 1; x++)
			for (int y = -1; y <= 1; y++)
				for (int z = -1; z <= 1; z++) {
					Grove near = x == 0 && y == 0 && z == 0 ? null : GROVES.get(SectionPos.offset(key, x, y, z));
					if (near != null)
						each.accept(near);
				}
	}

	/** A section's own lights and, after them, those of the sections round it that light some of the same blocks. */
	private static List<Vec3> withNeighbours(long key, Grove grove) {
		List<Vec3> all = new ArrayList<>(grove.lights);
		double share = 2 * UvLight.ROUND_REACH + 2;
		around(key, near -> {
			for (Vec3 light : near.lights)
				for (Vec3 own : grove.lights)
					if (light.distanceToSqr(own) < share * share) {
						all.add(light);
						break;
					}
		});
		return all;
	}

	/** One in somebody's hand shines round them, weakly. */
	private static void carry(Minecraft mc, ClientLevel level, Vec3 eye) {
		for (Carried carried : CARRIED_BY.values())
			carried.on = false;
		for (Player player : level.players()) {
			if (player.isSpectator() || !shines(player.getMainHandItem()) && !shines(player.getOffhandItem())
				|| eye.distanceToSqr(player.position()) > GONE * GONE)
				continue;
			Carried carried = CARRIED_BY.computeIfAbsent(player.getUUID(), id -> new Carried());
			carried.on = true;
			carried.at = player.getEyePosition().add(0, -0.35, 0);
			carried.beam.scanRound(level, List.of(carried.at), 1, UvLight.ROUND_REACH, CARRIED);
		}
		for (Iterator<Carried> it = CARRIED_BY.values().iterator(); it.hasNext();) {
			Carried carried = it.next();
			if (carried.on)
				continue;
			carried.beam.fade(level);
			if (carried.beam.isEmpty())
				it.remove();
		}
	}

	private static boolean shines(ItemStack stack) {
		return stack.getItem() instanceof BlockItem item && shines(item.getBlock().defaultBlockState());
	}

	static void draw(PoseStack ms, MultiBufferSource buffers, Frustum view, Vec3 eye, float partialTick) {
		for (Grove grove : GROVES.values()) {
			float much = seenFrom(grove, eye);
			if (much > 0 && view.isVisible(grove.reaches))
				grove.beam.drawRound(ms, buffers, UvRenderTypes.LIGHT, eye, much, 1);
		}
		for (Carried carried : CARRIED_BY.values())
			carried.beam.drawRound(ms, buffers, UvRenderTypes.LIGHT, eye, 1, partialTick);
	}

	private static float seenFrom(Grove grove, Vec3 eye) {
		return 1 - (float) Mth.clamp((Math.sqrt(grove.middle.distanceToSqr(eye)) - FADES) / (GONE - FADES), 0, 1);
	}

	/** Whether any stands or is carried near. */
	static boolean any() {
		return !GROVES.isEmpty() || !CARRIED_BY.isEmpty();
	}

	/** How strongly the one a player holds lights what is in their other hand. */
	static float inHand(Player player) {
		Carried carried = CARRIED_BY.get(player.getUUID());
		return carried == null || !carried.on ? 0 : CARRIED;
	}

	/** How strongly the nearest of them makes something at a point glow, in the dark. */
	static float strengthAt(ClientLevel level, Vec3 at) {
		float most = 0;
		for (Grove grove : GROVES.values())
			if (grove.middle.distanceToSqr(at) < 400)
				for (Vec3 light : grove.lights)
					most = Math.max(most, strength(level, light, at, UvLight.ROUND_REACH, 1, most));
		for (Carried carried : CARRIED_BY.values())
			if (carried.on)
				most = Math.max(most, strength(level, carried.at, at, UvLight.ROUND_REACH, CARRIED, most));
		return most;
	}

	private static float strength(ClientLevel level, Vec3 light, Vec3 at, double reach, float power, float most) {
		double far = light.distanceTo(at);
		float shine = far >= reach ? 0 : power * UvLight.round(far, reach);
		return shine > most && UvLight.clear(level, light, at, BlockPos.containing(at)) ? shine : 0;
	}

	/** Whether one that stands near, or is carried, makes a block glow now. */
	static boolean showsGlow(BlockPos pos) {
		for (Grove grove : GROVES.values())
			if (grove.beam.showsGlowRound(pos))
				return true;
		for (Carried carried : CARRIED_BY.values())
			if (carried.on && carried.beam.showsGlowRound(pos))
				return true;
		return false;
	}

	static void clear() {
		GROVES.clear();
		CARRIED_BY.clear();
	}
}
