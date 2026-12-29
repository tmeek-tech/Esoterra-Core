package com.mcremix.client.uv;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

import com.mcremix.McRemix;
import com.mcremix.registry.ModUv;
import com.mcremix.uv.UvLampItem;
import com.mcremix.uv.UvLight;
import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.level.ChunkEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * UV Lamps in hand (0.158.0): each lit one anybody near holds shines the way they look, from their eyes, so that what its
 * holder sees is what it lights. What it lights is found once a tick and drawn each frame ({@link UvBeam}). A lamp set
 * down draws its own ({@link UvLampRenderer}), and what gives off ultraviolet by itself is drawn with them
 * ({@link UvBlooms}).
 */
@Mod.EventBusSubscriber(modid = McRemix.ID, value = Dist.CLIENT)
public final class UvLampClient {
	/** How far off somebody else's lamp is still worth drawing. */
	private static final double FAR = 64;
	/** How strongly the lamp burns for each tick of its first, as its vapour strikes: a flash, a stutter, then steady. */
	private static final float[] STRIKING = { 0.7f, 0.25f, 0.05f, 0.05f, 0.8f, 0.3f, 0.5f, 0.65f, 0.75f, 0.85f, 0.92f,
		0.97f };

	private static final Map<UUID, Held> HELD = new HashMap<>();

	private static final class Held {
		final UvBeam beam = new UvBeam();
		boolean on;
		/** The game time it was switched on at. */
		long since;
	}

	private UvLampClient() {}

	/** The lamp's item model shows its tube lit when it is. */
	public static void setup() {
		ItemProperties.register(ModUv.UV_LAMP.asItem(), McRemix.asResource("lit"),
			(stack, level, entity, seed) -> UvLampItem.isLit(stack) ? 1 : 0);
	}

	/** How strongly a lamp burns this long after it was switched on, 0 to 1. */
	static float power(double ticks) {
		if (ticks < 0 || ticks >= STRIKING.length - 1)
			return ticks < 0 ? STRIKING[0] : 1;
		int tick = (int) ticks;
		return Mth.lerp((float) (ticks - tick), STRIKING[tick], STRIKING[tick + 1]);
	}

	@SubscribeEvent
	public static void onClientTick(TickEvent.ClientTickEvent event) {
		Minecraft mc = Minecraft.getInstance();
		if (event.phase != TickEvent.Phase.END || mc.level == null || mc.isPaused())
			return;
		UvBlooms.tick(mc, mc.level);
		for (Held held : HELD.values())
			held.on = false;
		for (Player player : mc.level.players()) {
			ItemStack lamp = UvLampItem.litIn(player);
			if (lamp == null || player.isSpectator()
				|| mc.gameRenderer.getMainCamera().getPosition().distanceToSqr(player.position()) > FAR * FAR)
				continue;
			Held held = HELD.computeIfAbsent(player.getUUID(), id -> new Held());
			held.on = true;
			held.since = UvLampItem.litSince(lamp);
			held.beam.scan(mc.level, player.getEyePosition(), player.getViewVector(1), atTheEye(mc, player));
		}
		for (Iterator<Held> it = HELD.values().iterator(); it.hasNext();) {
			Held held = it.next();
			if (held.on)
				continue;
			held.beam.fade(mc.level);
			if (held.beam.isEmpty())
				it.remove();
		}
	}

	private static boolean atTheEye(Minecraft mc, Player player) {
		return mc.getCameraEntity() == player && mc.options.getCameraType().isFirstPerson();
	}

	@SubscribeEvent
	public static void onRenderLevel(RenderLevelStageEvent event) {
		if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES)
			return;
		Minecraft mc = Minecraft.getInstance();
		MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
		if (!HELD.isEmpty() && mc.level != null) {
			Camera camera = event.getCamera();
			PoseStack ms = event.getPoseStack();
			float partialTick = event.getPartialTick();
			HELD.forEach((id, held) -> {
				Player player = mc.level.getPlayerByUUID(id);
				if (player == null)
					return;
				boolean eye = atTheEye(mc, player);
				Vec3 from = eye ? camera.getPosition() : player.getEyePosition(partialTick);
				Vec3 dir = eye ? new Vec3(camera.getLookVector()) : player.getViewVector(partialTick);
				held.beam.draw(ms, buffers, UvRenderTypes.LIGHT, camera.getPosition(), from, dir,
					held.on ? power(mc.level.getGameTime() - held.since + partialTick) : 0, partialTick);
			});
		}
		UvBlooms.draw(event.getPoseStack(), buffers, event.getFrustum(), event.getCamera().getPosition(), event.getPartialTick());
		// the lamps set down, drawn with the block entities, wait in the same buffer
		buffers.endBatch(UvRenderTypes.LIGHT);
	}

	/** Whether anything near gives off ultraviolet: a lamp, held or set down, or what does by itself. */
	static boolean anyLit() {
		for (Held held : HELD.values())
			if (held.on)
				return true;
		return UvLampRenderer.anyLit() || UvBlooms.any();
	}

	/** How strongly the lamp a player holds, or what else in their hand gives off ultraviolet, lights what is in the other. */
	static float inHand(Player player) {
		Held held = HELD.get(player.getUUID());
		return Math.max(UvBlooms.inHand(player), held == null || !held.on ? 0 : power(player.level().getGameTime() - held.since));
	}

	/** How strongly something at a point in the world glows, 0 to 1, by whichever light shines on it best. */
	static float strengthAt(ClientLevel level, Vec3 at) {
		float most = Math.max(UvLampRenderer.strengthAt(level, at), UvBlooms.strengthAt(level, at));
		for (Map.Entry<UUID, Held> entry : HELD.entrySet()) {
			Player player = entry.getValue().on ? level.getPlayerByUUID(entry.getKey()) : null;
			if (player != null)
				most = Math.max(most, strength(level, player.getEyePosition(), player.getViewVector(1), at)
					* power(level.getGameTime() - entry.getValue().since));
		}
		BlockPos pos = BlockPos.containing(at);
		return most <= 0 ? 0 : most * UvLight.shows(UvBeam.brightness(level, pos));
	}

	/** How strongly a lamp at {@code from}, shining along {@code dir}, makes something at a point glow, in the dark. */
	static float strength(Level level, Vec3 from, Vec3 dir, Vec3 at) {
		Vec3 to = at.subtract(from);
		double far = to.length();
		if (far < 0.05 || far > UvLight.REACH)
			return 0;
		float shine = UvLight.cone(to.dot(dir) / far) * UvLight.glow(far);
		return shine > 0 && UvLight.clear(level, from, at, BlockPos.containing(at)) ? shine : 0;
	}

	/** Whether a lamp somebody near holds, one set down or what gives off ultraviolet by itself makes a block glow now. */
	public static boolean showsGlow(ClientLevel level, BlockPos pos) {
		for (Map.Entry<UUID, Held> held : HELD.entrySet()) {
			Player player = level.getPlayerByUUID(held.getKey());
			if (held.getValue().on && player != null
				&& held.getValue().beam.showsGlow(pos, player.getEyePosition(), player.getViewVector(1)))
				return true;
		}
		return UvLampRenderer.showsGlow(level, pos) || UvBlooms.showsGlow(pos);
	}

	/** A block changed where the client can see it. */
	public static void blockChanged(BlockPos pos) {
		UvBlooms.blockChanged(pos);
	}

	@SubscribeEvent
	public static void onChunkLoad(ChunkEvent.Load event) {
		if (event.getLevel().isClientSide())
			UvBlooms.chunkCame(event.getChunk().getPos());
	}

	@SubscribeEvent
	public static void onLevelUnload(LevelEvent.Unload event) {
		if (event.getLevel().isClientSide())
			UvBlooms.clear();
	}

	@SubscribeEvent
	public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
		HELD.clear();
		UvBlooms.clear();
	}
}
