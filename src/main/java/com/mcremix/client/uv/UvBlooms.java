package com.mcremix.client.uv;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import javax.annotation.Nullable;

import org.joml.Matrix4f;

import com.mcremix.registry.ModTags;
import com.mcremix.uv.UvLight;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexFormat;

import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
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
import net.minecraft.world.level.ChunkPos;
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
 * between them is found together ({@link UvBeam#round}), again when a block there changes ({@link #blockChanged}).
 * <p>
 * A cave may be full of them, thousands within sight, so neither the looking nor the drawing may cost a frame (0.164.0): the
 * looking is done a millisecond or so a tick, the nearest first, and what it finds lies in a buffer on the graphics card
 * from then on, drawn in one go. Before that a grove of giants took 20 to 25 milliseconds of every frame.
 */
final class UvBlooms {
	/** How many sections of 16 blocks off they are looked for, and over how many ticks all of those are gone through. */
	private static final int SECTIONS = 3, ROUND = 10;
	/** Ticks between looks at what a section's light up where nothing changed, and the fewest where something keeps changing. */
	private static final int LOOK_AGAIN = 600, SOONEST = 10;
	/** How long a tick may look round for (nanoseconds), and with some in sight that have not been looked at yet. */
	private static final long BUDGET = 1_000_000, ARRIVING = 4_000_000;
	/** Those this near one another (blocks) count as one light: a giant's cap is a hundred of them side by side. */
	private static final double ALIKE = 2.2;
	/** How far off their light starts to fade from sight, and has gone. */
	private static final double FADES = 34, GONE = 46;
	/** How strongly one in a hand shines, next to one that stands. */
	private static final float CARRIED = 0.85f;

	private static final Long2ObjectMap<Grove> GROVES = new Long2ObjectOpenHashMap<>();
	private static final Map<UUID, Carried> CARRIED_BY = new HashMap<>();

	/** Sections a block has changed in since they were last gone through for lights. */
	private static final LongOpenHashSet CHANGED = new LongOpenHashSet();
	/** What the buffers are filled through, and an empty one to ask what form the game gives them now. */
	private static final BufferBuilder WRITER = new BufferBuilder(1 << 18), FORM = new BufferBuilder(256);
	/** Set when the textures are laid out anew, which leaves everything kept showing the wrong ones. */
	private static volatile boolean forget;

	/** All that stand in one section, and what they light. */
	private static final class Grove {
		/** Each of them, and the few of them that the rest are as good as beside ({@link #ALIKE}). */
		List<Vec3> all = List.of(), lights = List.of();
		final UvBeam beam = new UvBeam();
		/** A look round that is not done yet. */
		@Nullable
		UvBeam.Round looking;
		/** What was found, ready to draw about the section's lowest corner, or null if nothing was. */
		@Nullable
		VertexBuffer drawn;
		@Nullable
		VertexFormat form;
		final BlockPos corner;
		Vec3 middle = Vec3.ZERO;
		/** What all of them together can light. */
		AABB reaches = new AABB(BlockPos.ZERO);
		/** The game time it was last looked round at, and whether it has to be again. */
		long looked = Long.MIN_VALUE;
		boolean stale;

		Grove(BlockPos corner) {
			this.corner = corner;
		}

		boolean due(long now) {
			return looking != null || looked == Long.MIN_VALUE || now < looked || now - looked >= (stale ? SOONEST : LOOK_AGAIN);
		}

		/** Puts what the last look round found where the graphics card can draw it by itself. */
		void keep() {
			WRITER.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.NEW_ENTITY);
			beam.write(WRITER, corner);
			BufferBuilder.RenderedBuffer written = WRITER.endOrDiscardIfEmpty();
			if (written == null) {
				drop();
				return;
			}
			if (drawn == null)
				drawn = new VertexBuffer(VertexBuffer.Usage.STATIC);
			form = written.drawState().format();
			drawn.bind();
			drawn.upload(written);
			VertexBuffer.unbind();
		}

		void drop() {
			if (drawn != null)
				drawn.close();
			drawn = null;
			form = null;
		}
	}

	private static final class Carried {
		final UvBeam beam = new UvBeam();
		Vec3 at = Vec3.ZERO;
		boolean on;
		/** The game time it was last looked round at. */
		long looked = Long.MIN_VALUE;
	}

	private UvBlooms() {}

	static void tick(Minecraft mc, ClientLevel level) {
		if (forget) {
			clear();
			forget = false;
		}
		Vec3 eye = mc.gameRenderer.getMainCamera().getPosition();
		long now = level.getGameTime();
		find(level, SectionPos.of(BlockPos.containing(eye)), Math.floorMod(now, ROUND));
		if (now % 20 == 0)
			lookOver();
		List<Grove> due = new ArrayList<>();
		boolean arriving = false;
		for (ObjectIterator<Long2ObjectMap.Entry<Grove>> it = GROVES.long2ObjectEntrySet().iterator(); it.hasNext();) {
			Grove grove = it.next().getValue();
			if (grove.lights.isEmpty()) {
				grove.looking = null;
				grove.drop();
				grove.beam.fade(level);
				if (grove.beam.isEmpty())
					it.remove();
			} else if (grove.due(now) && grove.middle.distanceToSqr(eye) < GONE * GONE) {
				due.add(grove);
				arriving |= grove.looked == Long.MIN_VALUE;
			}
		}
		if (!due.isEmpty()) {
			// the one begun first, then the nearest
			due.sort(Comparator.comparingDouble(grove -> grove.looking != null ? -1 : grove.middle.distanceToSqr(eye)));
			long until = System.nanoTime() + (arriving ? ARRIVING : BUDGET);
			for (Grove grove : due)
				if (!look(level, grove, now, until) || System.nanoTime() - until >= 0)
					break;
		}
		carry(mc, level, eye, now);
	}

	/** Looks round for what a section's lights light, until the clock says {@code until}. Whether it got to the end. */
	private static boolean look(ClientLevel level, Grove grove, long now, long until) {
		if (grove.looking == null) {
			// what changes from here on is for the next look
			grove.stale = false;
			grove.looking = grove.beam.round(withNeighbours(SectionPos.asLong(grove.corner), grove), grove.lights.size(), UvLight.ROUND_REACH, 1);
		}
		if (!grove.beam.goOn(level, grove.looking, until))
			return false;
		grove.looking = null;
		// not every section's in the same tick from then on
		grove.looked = now - (grove.corner.asLong() >> 4 & 63);
		grove.beam.settle();
		grove.keep();
		return true;
	}

	/** A shader pack switched on or off has the game lay its buffers out another way: what was kept is written again in it. */
	private static void lookOver() {
		if (GROVES.isEmpty())
			return;
		FORM.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.NEW_ENTITY);
		BufferBuilder.RenderedBuffer empty = FORM.end();
		VertexFormat form = empty.drawState().format();
		empty.release();
		for (Grove grove : GROVES.values())
			if (grove.drawn != null && grove.looking == null && grove.form != form)
				grove.keep();
	}

	/** A block changed: what stands within reach of it is looked round for again. */
	static void blockChanged(BlockPos pos) {
		if (GROVES.isEmpty())
			return;
		CHANGED.add(SectionPos.asLong(pos));
		for (Grove grove : GROVES.values())
			if (grove.reaches.contains(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5))
				grove.stale = true;
	}

	/** A chunk came into sight: what lies beside it can now light what is in it. */
	static void chunkCame(ChunkPos at) {
		for (Grove grove : GROVES.values())
			if (Math.abs(SectionPos.blockToSectionCoord(grove.corner.getX()) - at.x) <= 1
				&& Math.abs(SectionPos.blockToSectionCoord(grove.corner.getZ()) - at.z) <= 1)
				grove.stale = true;
	}

	/** The textures were laid out anew. */
	static void forget() {
		forget = true;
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
					boolean known = GROVES.containsKey(key);
					// what is known stays as it is until a block there changes
					if (CHANGED.remove(key) || !known) {
						boolean some = !section.hasOnlyAir() && section.maybeHas(UvBlooms::shines);
						if (some || known)
							take(key, some ? shining(section, SectionPos.of(key)) : List.of());
					}
				}
			}
		// those left behind
		GROVES.long2ObjectEntrySet().removeIf(entry -> {
			if (!behind(entry.getLongKey(), at))
				return false;
			entry.getValue().drop();
			return true;
		});
		if (turn == 0)
			CHANGED.removeIf(key -> behind(key, at));
	}

	private static boolean behind(long key, SectionPos at) {
		return Math.max(Math.abs(SectionPos.x(key) - at.x()),
			Math.max(Math.abs(SectionPos.y(key) - at.y()), Math.abs(SectionPos.z(key) - at.z()))) > SECTIONS;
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
			GROVES.put(key, grove = new Grove(SectionPos.of(key).origin()));
		}
		if (grove.all.equals(lights))
			return;
		grove.all = lights;
		grove.lights = few(lights);
		grove.looking = null;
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

	/** As few of the lights as leave none further than {@link #ALIKE} from one of them. */
	private static List<Vec3> few(List<Vec3> lights) {
		List<Vec3> few = new ArrayList<>();
		for (Vec3 light : lights) {
			boolean beside = false;
			for (int i = few.size() - 1; i >= 0 && !beside; i--)
				beside = few.get(i).distanceToSqr(light) < ALIKE * ALIKE;
			if (!beside)
				few.add(light);
		}
		return few;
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
	private static void carry(Minecraft mc, ClientLevel level, Vec3 eye, long now) {
		for (Carried carried : CARRIED_BY.values())
			carried.on = false;
		for (Player player : level.players()) {
			if (player.isSpectator() || !shines(player.getMainHandItem()) && !shines(player.getOffhandItem())
				|| eye.distanceToSqr(player.position()) > GONE * GONE)
				continue;
			Carried carried = CARRIED_BY.computeIfAbsent(player.getUUID(), id -> new Carried());
			carried.on = true;
			Vec3 at = player.getEyePosition().add(0, -0.35, 0);
			// whoever stands still sees the same as a moment ago
			if (at.equals(carried.at) && now >= carried.looked && now - carried.looked < SOONEST) {
				carried.beam.settle();
				continue;
			}
			carried.at = at;
			carried.looked = now;
			carried.beam.scanRound(level, List.of(at), 1, UvLight.ROUND_REACH, CARRIED);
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
		boolean ready = false;
		for (Grove grove : GROVES.values()) {
			float much = seenFrom(grove, eye);
			if (much <= 0 || !view.isVisible(grove.reaches))
				continue;
			if (grove.lights.isEmpty())
				grove.beam.drawRound(ms, buffers, UvRenderTypes.LIGHT, eye, much, 1);
			if (grove.drawn == null)
				continue;
			if (!ready) {
				UvRenderTypes.LIGHT.setupRenderState();
				ready = true;
			}
			RenderSystem.setShaderColor(1, 1, 1, much);
			grove.drawn.bind();
			grove.drawn.drawWithShader(new Matrix4f(RenderSystem.getModelViewMatrix()).mul(ms.last().pose())
				.translate((float) (grove.corner.getX() - eye.x), (float) (grove.corner.getY() - eye.y), (float) (grove.corner.getZ() - eye.z)),
				RenderSystem.getProjectionMatrix(), RenderSystem.getShader());
		}
		if (ready) {
			VertexBuffer.unbind();
			RenderSystem.setShaderColor(1, 1, 1, 1);
			UvRenderTypes.LIGHT.clearRenderState();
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
		for (Grove grove : GROVES.values())
			grove.drop();
		GROVES.clear();
		CARRIED_BY.clear();
		CHANGED.clear();
	}
}
