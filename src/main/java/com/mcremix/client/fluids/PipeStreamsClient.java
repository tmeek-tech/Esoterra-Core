package com.mcremix.client.fluids;

import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

import org.joml.Matrix3f;
import org.joml.Matrix4f;

import com.mcremix.McRemix;
import com.mcremix.fluids.FluidHeat;
import com.mcremix.fluids.OpenEndStream;
import com.mcremix.fluids.PipeStreams;
import com.mcremix.fluids.PipeStreams.Path;
import com.mcremix.heat.HeatLevel;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.simibubi.create.content.fluids.FluidFX;
import com.simibubi.create.foundation.fluid.FluidHelper;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.extensions.common.IClientFluidTypeExtensions;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.level.ChunkEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fml.common.Mod;

/**
 * The streams out of open pipe ends, drawn ({@link PipeStreams}): Create's pipe says each tick that fluid goes out of an
 * end, and how fast it is going out, and the stream is drawn along the way it goes, as thick as the pipe's bore and
 * thinning as it falls faster, in the fluid's own flowing texture; where it lands it splashes. The way it goes is worked
 * out as the server works it out, so it is drawn landing where its fluid lands.
 */
@Mod.EventBusSubscriber(modid = McRemix.ID, value = Dist.CLIENT)
public final class PipeStreamsClient {
	/** How long a stream is still drawn after it was last said to flow, in ticks. */
	private static final int KEPT = 3;
	/** How far off a stream is still drawn, in blocks. */
	private static final double DRAWN = 128;
	/** How far off it splashes and is heard. */
	private static final double HEARD = 48;
	/** How much of the flowing texture a block of stream takes, as the game's own water running down a block side. */
	private static final float TEXTURE_PER_BLOCK = .5f;
	private static final RenderType TYPE = RenderType.entityTranslucent(InventoryMenu.BLOCK_ATLAS);

	private record Key(long pipe, Direction side) {}

	private static final class Stream {
		final BlockPos pipe;
		final Direction side;
		FluidStack fluid = FluidStack.EMPTY;
		int rate;
		long seen;
		List<Path> paths = List.of();
		long pathsAt = OpenEndStream.NEVER;
		int pathsRate = -1;
		int sound;

		Stream(BlockPos pipe, Direction side) {
			this.pipe = pipe;
			this.side = side;
		}
	}

	private static final Map<Key, Stream> STREAMS = new HashMap<>();

	private PipeStreamsClient() {}

	/**
	 * Create's pipe, on the client, each tick fluid goes out of its open end toward {@code side}, at {@code rate} mB a
	 * tick as the server last said: whether this draws it, and Create's own pouring is left out.
	 */
	public static boolean pouring(Level level, BlockPos pipe, Direction side, FluidStack fluid, int rate) {
		if (level != Minecraft.getInstance().level || rate <= 0 || !PipeStreams.streams(fluid))
			return false;
		Stream stream = STREAMS.computeIfAbsent(new Key(pipe.asLong(), side), k -> new Stream(pipe.immutable(), side));
		if (!stream.fluid.isFluidEqual(fluid))
			stream.pathsAt = OpenEndStream.NEVER;
		stream.fluid = fluid;
		stream.rate = rate;
		stream.seen = level.getGameTime();
		return true;
	}

	/** Whether the stream out of the end of {@code pipe} toward {@code side} is being drawn. */
	public static boolean drawn(Level level, BlockPos pipe, Direction side) {
		return level == Minecraft.getInstance().level && STREAMS.containsKey(new Key(pipe.asLong(), side));
	}

	/** How many streams are drawn, for the tests. */
	public static int count() {
		return STREAMS.size();
	}

	private static List<Path> paths(Level level, Stream stream) {
		long now = level.getGameTime();
		if (now - stream.pathsAt >= 10 || stream.rate != stream.pathsRate) {
			stream.paths = PipeStreams.paths(level, stream.pipe, stream.side, stream.rate);
			stream.pathsAt = now;
			stream.pathsRate = stream.rate;
		}
		return stream.paths;
	}

	@SubscribeEvent
	public static void onClientTick(TickEvent.ClientTickEvent event) {
		if (event.phase != TickEvent.Phase.END)
			return;
		Minecraft mc = Minecraft.getInstance();
		ClientLevel level = mc.level;
		if (level == null) {
			STREAMS.clear();
			return;
		}
		if (mc.isPaused() || STREAMS.isEmpty())
			return;
		long now = level.getGameTime();
		Vec3 camera = mc.gameRenderer.getMainCamera().getPosition();
		for (Iterator<Stream> it = STREAMS.values().iterator(); it.hasNext();) {
			Stream stream = it.next();
			if (now - stream.seen > KEPT || now < stream.seen) {
				it.remove();
				continue;
			}
			if (stream.pipe.distToCenterSqr(camera) < HEARD * HEARD)
				splash(level, stream);
		}
	}

	/**
	 * Drops fly off a stream as it goes, more the harder it is thrown, and where it lands it splashes: drops of itself
	 * thrown up and back the way it came, and white water where it lands in a liquid. It is heard where it lands.
	 */
	private static void splash(ClientLevel level, Stream stream) {
		List<Path> paths = paths(level, stream);
		if (paths.isEmpty())
			return;
		RandomSource random = level.random;
		double strength = Mth.clamp(stream.rate / 128.0, .1, 2);
		ParticleOptions drop = FluidFX.getFluidParticle(stream.fluid);
		boolean water = FluidHelper.isWater(stream.fluid.getFluid());
		boolean hot = FluidHelper.isLava(stream.fluid.getFluid()) || FluidHeat.of(stream.fluid).isAtLeast(HeatLevel.HOT);
		// what one tick's flow throws off, shared among the ways a fountain goes
		int spray = random.nextFloat() < strength * 2 ? 1 + random.nextInt(1 + (int) (strength * 3)) : 0;
		for (int i = 0; i < spray; i++) {
			List<Vec3> points = paths.get(random.nextInt(paths.size())).points();
			if (points.size() < 4)
				continue;
			// mostly from the far half, where a stream breaks up
			int at = points.size() / 3 + random.nextInt(points.size() * 2 / 3 - 1);
			Vec3 p = points.get(at), going = points.get(at + 1).subtract(p);
			level.addParticle(drop, p.x, p.y, p.z, going.x * 3 + (random.nextDouble() - .5) * .08,
				going.y * 3 + random.nextDouble() * .05, going.z * 3 + (random.nextDouble() - .5) * .08);
		}
		Vec3 heard = null;
		boolean intoLiquid = false;
		for (Path path : paths) {
			BlockHitResult hit = path.hit();
			if (hit == null)
				continue;
			Vec3 end = path.end();
			Vec3 coming = PipeStreams.velocityAtEnd(path);
			boolean liquid = !level.getFluidState(hit.getBlockPos()).isEmpty();
			double share = strength * 2 / paths.size();
			// drops thrown up and back the way it came, more and higher the harder it lands
			int drops = (int) share + (random.nextFloat() < share % 1 ? 1 : 0) + (random.nextInt(3) == 0 ? 1 : 0);
			for (int i = 0; i < drops; i++) {
				double up = .1 + random.nextDouble() * (.12 + .15 * strength);
				level.addParticle(drop, end.x, end.y + .05, end.z, -coming.x * .3 + (random.nextDouble() - .5) * .25, up,
					-coming.z * .3 + (random.nextDouble() - .5) * .25);
			}
			if (liquid || water)
				for (int i = 0; i < 1 + share * 2; i++)
					level.addParticle(ParticleTypes.SPLASH, end.x + (random.nextDouble() - .5) * .6, end.y + .1,
						end.z + (random.nextDouble() - .5) * .6, (random.nextDouble() - .5) * .1, .15, (random.nextDouble() - .5) * .1);
			if (hot && random.nextInt(8) == 0)
				level.addParticle(ParticleTypes.LAVA, end.x, end.y + .1, end.z, 0, 0, 0);
			if (heard == null) {
				heard = end;
				intoLiquid = liquid;
			}
		}
		if (heard == null || --stream.sound > 0)
			return;
		stream.sound = 10 + random.nextInt(14);
		SoundEvent sound = hot ? SoundEvents.LAVA_POP : intoLiquid ? SoundEvents.GENERIC_SPLASH : SoundEvents.BUCKET_EMPTY;
		float volume = (float) (hot ? .3 : intoLiquid ? .06 + .1 * Math.min(1, strength) : .12 + .12 * Math.min(1, strength));
		level.playLocalSound(heard.x, heard.y, heard.z, sound, SoundSource.BLOCKS, volume,
			1.2f + random.nextFloat() * .4f, false);
	}

	@SubscribeEvent
	public static void onRenderLevel(RenderLevelStageEvent event) {
		if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS || STREAMS.isEmpty())
			return;
		Minecraft mc = Minecraft.getInstance();
		ClientLevel level = mc.level;
		if (level == null)
			return;
		Vec3 camera = event.getCamera().getPosition();
		PoseStack ms = event.getPoseStack();
		MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
		VertexConsumer out = buffers.getBuffer(TYPE);
		float time = (level.getGameTime() % 24000) + event.getPartialTick();
		PoseStack.Pose pose = ms.last();
		for (Stream stream : STREAMS.values())
			if (stream.pipe.distToCenterSqr(camera) < DRAWN * DRAWN)
				draw(level, stream, out, pose.pose(), pose.normal(), camera, time);
		buffers.endBatch(TYPE);
	}

	/** Draws a stream as a ribbon along each way it goes, turned to face the eye, the flowing texture running along it. */
	private static void draw(ClientLevel level, Stream stream, VertexConsumer out, Matrix4f pose, Matrix3f normal,
		Vec3 camera, float time) {
		List<Path> paths = paths(level, stream);
		IClientFluidTypeExtensions client = IClientFluidTypeExtensions.of(stream.fluid.getFluid());
		TextureAtlasSprite sprite = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS)
			.apply(client.getFlowingTexture(stream.fluid));
		int tint = client.getTintColor(stream.fluid);
		int r = tint >> 16 & 255, g = tint >> 8 & 255, b = tint & 255;
		boolean clear = ItemBlockRenderTypes.getRenderLayer(stream.fluid.getFluid().defaultFluidState()) == RenderType
			.translucent();
		int alpha = Math.round((tint >>> 24 & 255) * (clear ? .84f : .97f));
		int glow = stream.fluid.getFluid().getFluidType().getLightLevel(stream.fluid);
		double speed = PipeStreams.speed(stream.rate);
		double bore = PipeStreams.radius(level.getBlockState(stream.pipe), stream.rate);
		// a fountain's ways rise together: thinner each, they look one jet till they part
		if (paths.size() > 1)
			bore *= .5;
		// the texture slides along as fast as the stream goes, up to what still looks like flow
		float slide = (float) Math.min(.12, speed * TEXTURE_PER_BLOCK) * time;
		// a glossy core, lighter, down the middle of each, so it reads as a round jet and not a flat strip
		int cr = r + (255 - r) * 2 / 5, cg = g + (255 - g) * 2 / 5, cb = b + (255 - b) * 2 / 5;
		for (Path path : paths) {
			ribbon(level, path, out, pose, normal, camera, sprite, r, g, b, alpha, glow, speed, bore, 0, slide);
			// on the jet's near side, so it is drawn over it, not into it
			ribbon(level, path, out, pose, normal, camera, sprite, cr, cg, cb, alpha / 2, glow, speed, bore * .38,
				bore * .6, slide * 1.3f);
		}
	}

	private static void ribbon(ClientLevel level, Path path, VertexConsumer out, Matrix4f pose, Matrix3f normal,
		Vec3 camera, TextureAtlasSprite sprite, int r, int g, int b, int alpha, int glow, double speed, double bore,
		double near, float slide) {
		List<Vec3> points = path.points();
		int n = points.size();
		if (n < 2)
			return;
		double startY = points.get(0).y;
		Vec3[] across = new Vec3[n];
		Vec3[] lifted = new Vec3[n];
		int[] light = new int[n];
		float[] along = new float[n];
		float length = 0;
		for (int i = 0; i < n; i++) {
			Vec3 p = points.get(i);
			if (i > 0)
				length += (float) p.distanceTo(points.get(i - 1));
			along[i] = length;
			Vec3 tangent = points.get(Math.min(n - 1, i + 1)).subtract(points.get(Math.max(0, i - 1)));
			Vec3 eye = camera.subtract(p);
			Vec3 side = tangent.cross(eye);
			if (side.lengthSqr() < 1e-8)
				side = tangent.cross(new Vec3(0, 1, 0));
			if (side.lengthSqr() < 1e-8)
				side = new Vec3(1, 0, 0);
			// as it falls faster it thins, as much flows through less
			double fast = Math.sqrt(speed * speed + 2 * PipeStreams.GRAVITY * Math.max(0, startY - p.y));
			double thick = bore * Mth.clamp(Math.sqrt(Math.max(speed, .02) / Math.max(fast, .02)), .6, 1.6);
			// it starts at the pipe's full bore, and the last bit spreads as it lands
			if (i == n - 1 && path.hit() != null)
				thick *= 1.35;
			across[i] = side.normalize().scale(thick);
			if (near > 0)
				lifted[i] = eye.lengthSqr() > near * near * 4 ? eye.normalize().scale(near) : Vec3.ZERO;
			int packed = LevelRenderer.getLightColor(level, BlockPos.containing(p));
			int block = Math.max(LightTexture.block(packed), glow), sky = LightTexture.sky(packed);
			light[i] = LightTexture.pack(block, sky);
		}
		float u0 = sprite.getU(4), u1 = sprite.getU(12);
		for (int i = 0; i + 1 < n; i++) {
			// where along the texture each end of this bit is, split where the texture repeats
			float t0 = along[i] * TEXTURE_PER_BLOCK - slide, t1 = along[i + 1] * TEXTURE_PER_BLOCK - slide;
			if (t1 <= t0)
				continue;
			float from = t0;
			while (from < t1) {
				float tile = (float) Math.floor(from);
				float to = Math.min(t1, tile + 1);
				float f0 = (from - t0) / (t1 - t0), f1 = (to - t0) / (t1 - t0);
				Vec3 a = lerp(points.get(i), points.get(i + 1), f0), c = lerp(points.get(i), points.get(i + 1), f1);
				if (near > 0) {
					a = a.add(lerp(lifted[i], lifted[i + 1], f0));
					c = c.add(lerp(lifted[i], lifted[i + 1], f1));
				}
				Vec3 wa = lerp(across[i], across[i + 1], f0), wc = lerp(across[i], across[i + 1], f1);
				float v0 = sprite.getV((from - tile) * 16), v1 = sprite.getV((to - tile) * 16);
				int la = f0 < .5f ? light[i] : light[i + 1], lc = f1 < .5f ? light[i] : light[i + 1];
				// drawn from the eye, so far from the world's middle it doesn't shake
				a = a.subtract(camera);
				c = c.subtract(camera);
				vertex(out, pose, normal, a.subtract(wa), r, g, b, alpha, u0, v0, la);
				vertex(out, pose, normal, a.add(wa), r, g, b, alpha, u1, v0, la);
				vertex(out, pose, normal, c.add(wc), r, g, b, alpha, u1, v1, lc);
				vertex(out, pose, normal, c.subtract(wc), r, g, b, alpha, u0, v1, lc);
				from = to;
			}
		}
	}

	private static Vec3 lerp(Vec3 a, Vec3 b, float t) {
		return new Vec3(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t, a.z + (b.z - a.z) * t);
	}

	private static void vertex(VertexConsumer out, Matrix4f pose, Matrix3f normal, Vec3 at, int r, int g, int b, int a,
		float u, float v, int light) {
		out.vertex(pose, (float) at.x, (float) at.y, (float) at.z)
			.color(r, g, b, a)
			.uv(u, v)
			.overlayCoords(OverlayTexture.NO_OVERLAY)
			.uv2(light)
			.normal(normal, 0, 1, 0)
			.endVertex();
	}

	@SubscribeEvent
	public static void onLevelUnload(LevelEvent.Unload event) {
		if (event.getLevel().isClientSide()) {
			STREAMS.clear();
			TintedWater.forget();
		}
	}

	@SubscribeEvent
	public static void onChunkUnload(ChunkEvent.Unload event) {
		if (event.getLevel() != null && event.getLevel().isClientSide())
			TintedWater.forget(event.getChunk().getPos().x, event.getChunk().getPos().z);
	}
}
