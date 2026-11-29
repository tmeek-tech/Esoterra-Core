package com.mcremix.client.fluids;

import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

import com.mcremix.McRemix;
import com.mcremix.fluids.FluidHeat;
import com.mcremix.fluids.OpenEndStream;
import com.mcremix.fluids.PipeStreams;
import com.mcremix.fluids.PipeStreams.Path;
import com.mcremix.heat.HeatLevel;
import com.simibubi.create.foundation.fluid.FluidHelper;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.level.ChunkEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fml.common.Mod;

/**
 * The streams out of open pipe ends, drawn as drops ({@link PipeStreams}, 0.51.2, Taran: "Can you make it particles and
 * fall more than like an arc?"): Create's pipe says each tick that fluid goes out of an end, and how fast as the server
 * last said, and the end throws out drops of the liquid ({@link StreamDrop}), as many as the flow is strong, from across
 * its bore and spread through the tick so they come out as a stream. Each is thrown as the server throws the stream,
 * scattered a little, and falls as it works the stream out to fall, so the drops come down where the fluid lands;
 * there they splash, and the stream is heard.
 */
@Mod.EventBusSubscriber(modid = McRemix.ID, value = Dist.CLIENT)
public final class PipeStreamsClient {
	/** How long a stream still pours after it was last said to flow, in ticks. */
	private static final int KEPT = 3;
	/** How far off a stream's drops are thrown, in blocks. */
	private static final double SHOWN = 96;
	/** How far off it is heard. */
	private static final double HEARD = 48;
	/** The most drops a stream throws a tick, at full flow; a fountain throws twice as many, all round. */
	private static final double MOST_DROPS = 8;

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
	 * tick as the server last said: whether this throws it as drops, and Create's own pouring is left out.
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

	/** Whether the stream out of the end of {@code pipe} toward {@code side} is being thrown as drops. */
	public static boolean drawn(Level level, BlockPos pipe, Direction side) {
		return level == Minecraft.getInstance().level && STREAMS.containsKey(new Key(pipe.asLong(), side));
	}

	/** How many streams are pouring, for the tests. */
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
			double far = stream.pipe.distToCenterSqr(camera);
			if (far < SHOWN * SHOWN)
				spray(level, stream);
			if (far < HEARD * HEARD)
				sound(level, stream);
		}
	}

	/**
	 * One tick's drops out of the end: more the stronger the flow (fewer with fewer particles set), each from somewhere
	 * across the bore, thrown as the server throws the stream, a fountain's all round it, and scattered a little, more
	 * the harder it is thrown, so the stream spreads and breaks up as it falls; a fountain's less, so it rises as one
	 * jet and opens at the top.
	 */
	private static void spray(ClientLevel level, Stream stream) {
		RandomSource random = level.random;
		Minecraft mc = Minecraft.getInstance();
		boolean fountain = stream.side == Direction.UP;
		double share = switch (mc.options.particles().get()) {
			case ALL -> 1;
			case DECREASED -> .5;
			case MINIMAL -> .25;
		};
		double count = Mth.clamp(1 + stream.rate / 16.0, 1, MOST_DROPS) * (fountain ? 2 : 1) * share;
		int drops = (int) count + (random.nextDouble() < count % 1 ? 1 : 0);
		if (drops == 0)
			return;
		double bore = PipeStreams.radius(level.getBlockState(stream.pipe), stream.rate);
		Direction side = stream.side;
		Vec3 out = Vec3.atLowerCornerOf(side.getNormal());
		Vec3 across = side.getAxis() == Direction.Axis.X ? new Vec3(0, 0, 1) : new Vec3(1, 0, 0);
		Vec3 along = side.getAxis() == Direction.Axis.Y ? new Vec3(0, 0, 1) : new Vec3(0, 1, 0);
		// clear of the end: a drop's box sits on its middle, and hangs from it under an end facing down
		Vec3 start = PipeStreams.start(level, stream.pipe, side).add(out.scale(.03));
		if (side == Direction.DOWN)
			start = start.add(0, -.04, 0);
		for (int i = 0; i < drops; i++) {
			Vec3 v = PipeStreams.thrown(side, stream.rate, random.nextDouble() * Math.PI * 2);
			// a fountain's jet holds together till it opens at the top
			double scatter = fountain ? .004 + v.length() * .015 : .006 + v.length() * .04;
			v = v.add(random.nextGaussian() * scatter, random.nextGaussian() * scatter, random.nextGaussian() * scatter);
			double r = Math.sqrt(random.nextDouble()) * bore * .7, turn = random.nextDouble() * Math.PI * 2;
			Vec3 at = start.add(across.scale(Math.cos(turn) * r)).add(along.scale(Math.sin(turn) * r));
			// spread through the tick, so they come out as a stream and not in puffs
			at = at.add(v.scale((i + random.nextDouble()) / drops));
			float size = (float) (bore * (fountain ? .45 : .55) * (.8 + random.nextDouble() * .5));
			mc.particleEngine.add(new StreamDrop(level, stream.fluid, at, v, size, true));
		}
	}

	/** Where the stream lands it is heard, as a splash into a liquid, pouring onto a block, or popping if it is hot. */
	private static void sound(ClientLevel level, Stream stream) {
		if (--stream.sound > 0)
			return;
		Path landing = null;
		for (Path path : paths(level, stream))
			if (path.hit() != null) {
				landing = path;
				break;
			}
		if (landing == null)
			return;
		RandomSource random = level.random;
		stream.sound = 10 + random.nextInt(14);
		double strength = Mth.clamp(stream.rate / 128.0, .1, 2);
		BlockHitResult hit = landing.hit();
		boolean intoLiquid = !level.getFluidState(hit.getBlockPos()).isEmpty();
		boolean hot = FluidHelper.isLava(stream.fluid.getFluid()) || FluidHeat.of(stream.fluid).isAtLeast(HeatLevel.HOT);
		SoundEvent sound = hot ? SoundEvents.LAVA_POP : intoLiquid ? SoundEvents.GENERIC_SPLASH : SoundEvents.BUCKET_EMPTY;
		float volume = (float) (hot ? .3 : intoLiquid ? .06 + .1 * Math.min(1, strength) : .12 + .12 * Math.min(1, strength));
		Vec3 end = landing.end();
		level.playLocalSound(end.x, end.y, end.z, sound, SoundSource.BLOCKS, volume, 1.2f + random.nextFloat() * .4f,
			false);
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
