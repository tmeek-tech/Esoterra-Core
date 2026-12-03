package com.mcremix.gametest;

import static com.mcremix.gametest.GT.p;

import java.lang.reflect.Field;
import java.util.List;
import java.util.Optional;

import com.mcremix.McRemix;
import com.mcremix.fluids.MoltenMetal;
import com.mcremix.fluids.OpenEndStream;
import com.mcremix.fluids.PipeStreams;
import com.mcremix.fluids.WaterTints;
import com.mcremix.kinetics.KineticFamilies;
import com.mcremix.registry.ModFluids;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllFluids;
import com.simibubi.create.content.fluids.FluidTransportBehaviour;
import com.simibubi.create.content.fluids.OpenEndedPipe;
import com.simibubi.create.content.fluids.PipeConnection;
import com.simibubi.create.content.fluids.pipes.FluidPipeBlock;
import com.simibubi.create.content.fluids.pump.PumpBlock;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * A liquid pushed out of an open pipe end leaves as a stream (0.50.0, Taran): poured out of the side of a pipe as far as
 * its flow throws it, falling steeply (0.51.2), up as a fountain that falls back round its pipe, each bucket's worth
 * landing where the stream does; into water it colours the water, lava makes stone and molten metal sinks and sets;
 * what stands in it is shoved and splashed.
 */
@GameTestHolder(McRemix.ID)
@PrefixGameTestTemplate(false)
public class PipeStreamTests {
	/**
	 * A line along +x at height {@code y} in row {@code z}: a source of {@code fluid}, Create's pump pushing east (its
	 * cog beside it, south, turning at {@code rpm}: steel past 128 RPM) and two copper pipes, the last open at its east
	 * end. Returns that pipe.
	 */
	static BlockPos jet(GameTestHelper h, int y, int z, Fluid fluid, int rpm) {
		BlockPos start = p(1, y, z);
		FluidPartTests.source(h, start, fluid);
		BlockPos pump = start.east();
		h.setBlock(pump, AllBlocks.MECHANICAL_PUMP.getDefaultState().setValue(PumpBlock.FACING, Direction.EAST));
		Block cog = rpm > 128 ? KineticFamilies.get("steel_cogwheel").get() : AllBlocks.COGWHEEL.get();
		h.setBlock(pump.south(), cog.defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.X));
		GT.motor(h, start.south(), Direction.EAST, rpm);
		FluidPipeBlock pipe = (FluidPipeBlock) AllBlocks.FLUID_PIPE.get();
		h.setBlock(pump.east(), pipe.getAxisState(Direction.Axis.X));
		h.setBlock(pump.east(2), pipe.getAxisState(Direction.Axis.X));
		return pump.east(2);
	}

	/** Glass walls {@code height} high from y 2 along the edges of x0..x1, z0..z1, so what lands inside stays inside. */
	static void basin(GameTestHelper h, int x0, int x1, int z0, int z1, int height) {
		for (int y = 2; y < 2 + height; y++)
			for (int x = x0; x <= x1; x++)
				for (int z = z0; z <= z1; z++)
					if (x == x0 || x == x1 || z == z0 || z == z1)
						h.setBlock(p(x, y, z), Blocks.GLASS);
	}

	/** Water sources filling x0..x1, y0..y1, z0..z1. */
	static void water(GameTestHelper h, int x0, int x1, int z0, int z1, int y0, int y1) {
		for (int y = y0; y <= y1; y++)
			for (int x = x0; x <= x1; x++)
				for (int z = z0; z <= z1; z++)
					h.setBlock(p(x, y, z), Blocks.WATER);
	}

	static FluidState fluid(GameTestHelper h, BlockPos rel) {
		return h.getLevel().getFluidState(h.absolutePos(rel));
	}

	/** The stream out of the open east end of the pipe at {@code rel}. */
	static OpenEndStream stream(GameTestHelper h, BlockPos rel, Direction side) {
		FluidTransportBehaviour pipe = BlockEntityBehaviour.get(h.getLevel(), h.absolutePos(rel),
			FluidTransportBehaviour.TYPE);
		PipeConnection connection = pipe == null ? null : pipe.getConnection(side);
		h.assertTrue(connection != null, "the pipe should have a connection " + side);
		Object end;
		try {
			Field source = PipeConnection.class.getDeclaredField("source");
			source.setAccessible(true);
			end = ((Optional<?>) source.get(connection)).orElse(null);
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException("can't read what a pipe connection comes from", e);
		}
		h.assertTrue(end instanceof OpenEndedPipe, "the pipe should be open " + side + ", it ends in " + end);
		return ((OpenEndStream.Holder) end).esoterra_core$stream();
	}

	/** The stream out of the end of the pipe at {@code rel} toward {@code side}, or null while it isn't an open end. */
	static OpenEndStream streamIfAny(GameTestHelper h, BlockPos rel, Direction side) {
		FluidTransportBehaviour pipe = BlockEntityBehaviour.get(h.getLevel(), h.absolutePos(rel),
			FluidTransportBehaviour.TYPE);
		PipeConnection connection = pipe == null ? null : pipe.getConnection(side);
		if (connection == null)
			return null;
		try {
			Field source = PipeConnection.class.getDeclaredField("source");
			source.setAccessible(true);
			return ((Optional<?>) source.get(connection)).orElse(null) instanceof OpenEndStream.Holder end
				? end.esoterra_core$stream() : null;
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException("can't read what a pipe connection comes from", e);
		}
	}

	/**
	 * 32 mB a tick (a pump at 64 RPM) pours out of the side of a pipe 2.5 blocks above the floor and lands 1.5 blocks
	 * out from the end, and 64 mB a tick 2.15 out, coming down steeply; nothing is poured just in front of the end, as
	 * Create would.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 200)
	public static void aStreamLandsAsFarAsItsFlowThrowsIt(GameTestHelper h) {
		BlockPos slow = jet(h, 4, 4, Fluids.WATER, 64), fast = jet(h, 4, 11, Fluids.WATER, 128);
		basin(h, 5, 15, 1, 7, 1);
		basin(h, 5, 15, 8, 14, 1);
		int[] landed = { -1, -1 };
		h.onEachTick(() -> {
			for (int i = 0; i < 2; i++)
				for (int x = 5; x <= 14 && landed[i] < 0; x++)
					if (fluid(h, p(x, 2, i == 0 ? 4 : 11)).isSource())
						landed[i] = x;
		});
		h.runAtTickTime(180, () -> {
			h.assertTrue(landed[0] >= 0 && landed[1] >= 0, "both streams should have landed, at " + landed[0] + " and "
				+ landed[1]);
			h.assertTrue(landed[0] >= 6 && landed[0] <= 7, "the slower stream should land about 1.5 blocks out, at x 6, not "
				+ landed[0]);
			h.assertTrue(landed[1] >= 7 && landed[1] <= 8 && landed[1] > landed[0], "the faster about 2.15 out, at x 7, not "
				+ landed[1]);
			List<Vec3> points = PipeStreams.paths(h.getLevel(), h.absolutePos(fast), Direction.EAST, 64).get(0).points();
			Vec3 last = points.get(points.size() - 1).subtract(points.get(points.size() - 2));
			h.assertTrue(-last.y > 1.5 * Math.abs(last.x), "it should come down steeply, falling more than it goes out, not "
				+ last);
			for (BlockPos end : new BlockPos[] { slow, fast }) {
				h.assertTrue(fluid(h, end.east()).isEmpty(), "nothing should be poured just in front of the end");
				h.assertTrue(stream(h, end, Direction.EAST).rate(h.getLevel()) > 0, "the end should be pouring still");
			}
			h.succeed();
		});
	}

	/**
	 * Create's open end takes a single mB in the tick after each bucket goes out: the stream is thrown as hard all
	 * through, so each bucket lands as far out and the players near aren't told it faltered.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 260)
	public static void aStreamIsThrownAsHardThroughEachBucket(GameTestHelper h) {
		BlockPos end = jet(h, 4, 4, Fluids.WATER, 128);
		basin(h, 5, 15, 1, 7, 1);
		int[] least = { Integer.MAX_VALUE }, going = { 0 };
		h.onEachTick(() -> {
			OpenEndStream stream = streamIfAny(h, end, Direction.EAST);
			if (stream == null || stream.throwing() <= 0)
				return;
			going[0]++;
			least[0] = Math.min(least[0], Math.min(stream.throwing(), stream.rate(h.getLevel())));
		});
		h.runAtTickTime(240, () -> {
			h.assertTrue(going[0] > 100, "the stream should have been going a while, not " + going[0] + " ticks");
			h.assertTrue(least[0] >= 60, "it should be thrown at 64 mB a tick all through, it fell to " + least[0]);
			h.succeed();
		});
	}

	/** An end facing up throws a fountain, which falls back all round its pipe, a bucket each way in turn. */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 260)
	public static void aFountainFallsBackRoundItsPipe(GameTestHelper h) {
		// the pump, its cog and the motor sit in and under the floor, out of the fountain's way
		BlockPos pump = p(8, 1, 8);
		FluidPartTests.source(h, pump.below(), Fluids.WATER);
		h.setBlock(pump, AllBlocks.MECHANICAL_PUMP.getDefaultState().setValue(PumpBlock.FACING, Direction.UP));
		Block cog = KineticFamilies.get("steel_cogwheel").get();
		h.setBlock(pump.east(), cog.defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.Y));
		GT.motor(h, pump.east().below(), Direction.UP, 256);
		h.setBlock(pump.above(), ((FluidPipeBlock) AllBlocks.FLUID_PIPE.get()).getAxisState(Direction.Axis.Y));
		basin(h, 3, 13, 3, 13, 1);
		// at 128 mB a tick it rises 8 blocks, and lands 2 out from the middle of the pipe
		BlockPos[] ring = { p(8, 2, 6), p(10, 2, 8), p(8, 2, 10), p(6, 2, 8) };
		boolean[] landed = new boolean[4];
		h.onEachTick(() -> {
			for (int i = 0; i < 4; i++)
				landed[i] |= fluid(h, ring[i]).isSource();
		});
		h.succeedWhen(() -> {
			for (int i = 0; i < 4; i++)
				h.assertTrue(landed[i], "the fountain should fall back " + Direction.from2DDataValue(i + 2) + " of the pipe too");
			h.assertTrue(fluid(h, pump.above(2)).isEmpty(), "nothing should be poured on top of the pipe");
		});
	}

	/**
	 * Honey poured into a pond colours the water: each bucket where it lands, and from there it spreads through the
	 * pond. No honey is set down in the water.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 300)
	public static void aStreamColoursTheWaterItLandsIn(GameTestHelper h) {
		Fluid honey = AllFluids.HONEY.get().getSource();
		jet(h, 4, 4, honey, 64);
		basin(h, 5, 15, 1, 7, 1);
		water(h, 6, 14, 2, 6, 2, 2);
		FluidStack poured = new FluidStack(honey, 1000);
		h.succeedWhen(() -> {
			WaterTints tints = WaterTints.get(h.getLevel());
			float total = 0;
			int coloured = 0;
			for (int x = 6; x <= 14; x++)
				for (int z = 2; z <= 6; z++) {
					BlockPos at = p(x, 2, z);
					h.assertTrue(fluid(h, at).is(net.minecraft.tags.FluidTags.WATER), "the pond should still be water at "
						+ at);
					float in = tints.amountAt(h.absolutePos(at), poured);
					total += in;
					if (in > 0)
						coloured++;
				}
			h.assertTrue(total > 1.95f, "two buckets of honey should be in the pond, not " + total);
			h.assertTrue(coloured >= 12, "it should have spread through the pond, it is in " + coloured + " blocks");
		});
	}

	/** Lava poured into water makes stone where it lands, as Create's spills do. */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 240)
	public static void lavaPouredIntoWaterTurnsItToStone(GameTestHelper h) {
		jet(h, 4, 4, Fluids.LAVA, 64);
		basin(h, 5, 15, 1, 7, 1);
		water(h, 6, 14, 2, 6, 2, 2);
		BlockPos[] first = { null };
		h.onEachTick(() -> {
			for (int x = 6; x <= 14 && first[0] == null; x++)
				for (int z = 2; z <= 6 && first[0] == null; z++)
					if (!h.getBlockState(p(x, 2, z)).is(Blocks.WATER))
						first[0] = p(x, 2, z);
		});
		h.succeedWhen(() -> {
			h.assertTrue(first[0] != null, "the lava should have landed in the pond");
			GT.assertIs(h, first[0], Blocks.STONE);
			// from 1.6 blocks above the water, 32 mB a tick lands 1.2 out from the end
			h.assertTrue(first[0].getX() >= 6 && first[0].getX() <= 7 && first[0].getZ() == 4,
				"it should land about 1.2 blocks out from the end, not at " + first[0]);
		});
	}

	/** Molten zinc poured into water sinks, and sets as rough zinc on the bottom, under the water. */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 240)
	public static void moltenMetalSinksAndSetsOnTheBottom(GameTestHelper h) {
		jet(h, 5, 4, MoltenMetal.ZINC.fluid(), 64);
		basin(h, 5, 15, 1, 7, 2);
		water(h, 6, 14, 2, 6, 2, 3);
		Block rough = ModFluids.molten(MoltenMetal.ZINC).rough().get();
		h.succeedWhen(() -> {
			BlockPos set = null;
			for (int x = 6; x <= 14 && set == null; x++)
				for (int z = 2; z <= 6 && set == null; z++)
					if (h.getBlockState(p(x, 2, z)).is(rough))
						set = p(x, 2, z);
			h.assertTrue(set != null, "rough zinc should have set on the bottom of the pond");
			h.assertTrue(h.getBlockState(set.above()).is(Blocks.WATER), "with the water still over it");
			for (int x = 6; x <= 14; x++)
				for (int z = 2; z <= 6; z++)
					h.assertFalse(h.getBlockState(p(x, 3, z)).is(rough), "nothing should set at the top of the water");
		});
	}

	/** What stands in a stream of water is shoved along it, and put out if it was burning. */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 200)
	public static void aStreamShovesAndDousesWhatStandsInIt(GameTestHelper h) {
		// 128 mB a tick, which clears the pillar and lands beyond it, 3.1 out
		BlockPos end = jet(h, 4, 4, Fluids.WATER, 256);
		basin(h, 4, 15, 1, 7, 1);
		// a pig on a pillar just in front of the end, in the stream's way
		h.setBlock(p(5, 2, 4), Blocks.STONE);
		h.setBlock(p(5, 3, 4), Blocks.STONE);
		Mob pig = h.spawnWithNoFreeWill(EntityType.PIG, p(5, 4, 4));
		pig.setSecondsOnFire(30);
		double startX = pig.getX();
		h.succeedWhen(() -> {
			h.assertTrue(stream(h, end, Direction.EAST).rate(h.getLevel()) > 0, "the end should be pouring");
			h.assertFalse(pig.isOnFire(), "the stream should have put the pig out");
			h.assertFalse(pig.isInWater(), "the stream itself, not water it stood in");
			h.assertTrue(pig.getX() > startX + .15, "the stream should shove the pig along, it moved "
				+ (pig.getX() - startX));
		});
	}

	/** Water poured into a lake or the sea is taken in: nothing piles up where it lands, and the pipe keeps pouring. */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 260)
	public static void aStreamIntoABigBodyIsTakenIn(GameTestHelper h) {
		BlockPos end = jet(h, 5, 4, Fluids.WATER, 64);
		basin(h, 5, 15, 0, 8, 2);
		// 9 by 7, 2 deep: more than a small pool
		water(h, 6, 14, 1, 7, 2, 3);
		h.runAtTickTime(240, () -> {
			for (int x = 5; x <= 15; x++)
				for (int z = 0; z <= 8; z++)
					h.assertTrue(fluid(h, p(x, 4, z)).isEmpty(), "nothing should pile up on the lake, but at " + p(x, 4, z));
			h.assertTrue(stream(h, end, Direction.EAST).rate(h.getLevel()) > 0, "the pipe should still be pouring");
			h.succeed();
		});
	}

	/**
	 * A pond full to its first layer, with a source of the next on it: a bucket landing in the first layer under that
	 * source, as a stream worked out before the pond rose would land it, goes into the layer above, not nowhere.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 20)
	public static void aFullPondRisesIntoItsLayerAbove(GameTestHelper h) {
		basin(h, 6, 10, 6, 10, 3);
		water(h, 7, 9, 7, 9, 2, 2);
		h.setBlock(p(8, 3, 8), Blocks.WATER);
		BlockPos hit = h.absolutePos(p(8, 2, 8));
		Vec3 at = Vec3.atCenterOf(hit).add(0, .4, 0);
		PipeStreams.Path path = new PipeStreams.Path(List.of(at.add(.3, .5, 0), at),
			new BlockHitResult(at, Direction.UP, hit, false), false);
		PipeStreams.Outcome landed = PipeStreams.land(h.getLevel(), path, new FluidStack(Fluids.WATER, 1000), false);
		h.assertTrue(landed == PipeStreams.Outcome.PLACED, "it should have gone into the layer above, not " + landed);
		int sources = 0;
		for (int x = 7; x <= 9; x++)
			for (int z = 7; z <= 9; z++)
				if (fluid(h, p(x, 3, z)).isSource())
					sources++;
		h.assertTrue(sources == 2, "the layer above should hold two sources now, not " + sources);
		h.succeed();
	}

	/** A stream grazing a corner, where the block beside the face it hit is filled too, lands on top of what it hit. */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 20)
	public static void aStreamGrazingACornerLandsOnTop(GameTestHelper h) {
		h.setBlock(p(8, 2, 8), Blocks.STONE);
		h.setBlock(p(7, 2, 8), Blocks.STONE);
		BlockPos hit = h.absolutePos(p(8, 2, 8));
		Vec3 at = Vec3.atCenterOf(hit).add(-.5, .45, 0);
		PipeStreams.Path path = new PipeStreams.Path(List.of(at.add(-.3, .3, 0), at),
			new BlockHitResult(at, Direction.WEST, hit, false), false);
		PipeStreams.Outcome landed = PipeStreams.land(h.getLevel(), path, new FluidStack(Fluids.WATER, 1000), false);
		h.assertTrue(landed == PipeStreams.Outcome.PLACED, "it should have landed, not " + landed);
		h.assertTrue(fluid(h, p(8, 3, 8)).isSource(), "it should be on top of the block it hit");
		h.succeed();
	}

	/**
	 * A fountain rises as high as its flow throws it, 8 blocks at 128 mB a tick and half as high at half the flow, slowed
	 * by the air as the game's drops are.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 20)
	public static void aFountainRisesAsHighAsItsFlowThrowsIt(GameTestHelper h) {
		BlockPos pipe = p(8, 2, 8);
		h.setBlock(pipe, ((FluidPipeBlock) AllBlocks.FLUID_PIPE.get()).getAxisState(Direction.Axis.Y));
		BlockPos at = h.absolutePos(pipe);
		for (int flow : new int[] { 64, 128 }) {
			double top = Double.NEGATIVE_INFINITY;
			for (PipeStreams.Path path : PipeStreams.paths(h.getLevel(), at, Direction.UP, flow))
				for (Vec3 point : path.points())
					top = Math.max(top, point.y);
			double rose = top - (at.getY() + 1), want = flow / 16.0;
			h.assertTrue(Math.abs(rose - want) < .3, "at " + flow + " mB a tick it should rise " + want + " blocks, not "
				+ rose);
		}
		h.succeed();
	}

	/**
	 * A mob over a fountain is in all eight of its ways where they rise together, and is shoved once, as by one
	 * stream: not eight times over, which would lift it.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 20)
	public static void aMobOverAFountainIsShovedOnce(GameTestHelper h) {
		BlockPos pipe = p(8, 2, 8);
		h.setBlock(pipe, ((FluidPipeBlock) AllBlocks.FLUID_PIPE.get()).getAxisState(Direction.Axis.Y));
		Mob pig = h.spawnWithNoFreeWill(EntityType.PIG, pipe.above());
		List<PipeStreams.Path> ways = PipeStreams.paths(h.getLevel(), h.absolutePos(pipe), Direction.UP, 128);
		h.assertTrue(ways.size() == PipeStreams.FOUNTAIN_WAYS, "a fountain should go " + PipeStreams.FOUNTAIN_WAYS
			+ " ways, not " + ways.size());
		pig.setDeltaMovement(Vec3.ZERO);
		PipeStreams.wet(h.getLevel(), ways, new FluidStack(Fluids.WATER, 1000), 128);
		double up = pig.getDeltaMovement().y;
		h.assertTrue(up > .01 && up < .05, "it should be shoved up once, about .03, not " + up);
		h.succeed();
	}

	/**
	 * Colour in a closed pond spreads till the pond is evenly coloured, and keeps it all: none is lost, and none gets
	 * out. Water that goes loses its colour, and the colour is kept with the world.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 100)
	public static void colourSpreadsEvenlyThroughAClosedPond(GameTestHelper h) {
		basin(h, 3, 9, 3, 9, 2);
		water(h, 4, 8, 4, 8, 2, 3);
		FluidStack honey = new FluidStack(AllFluids.HONEY.get().getSource(), 1000);
		WaterTints tints = WaterTints.get(h.getLevel());
		WaterTints.deposit(h.getLevel(), h.absolutePos(p(6, 2, 6)), honey, 1);
		for (int i = 0; i < 4; i++)
			tints.step(h.getLevel());
		BlockPos gone = h.absolutePos(p(6, 3, 6));
		h.assertTrue(tints.amountAt(gone) > 0, "the colour should have spread up into the water over where it went in");
		h.setBlock(p(6, 3, 6), Blocks.STONE);
		tints.step(h.getLevel());
		h.assertTrue(tints.amountAt(gone) == 0, "water that is gone should lose its colour");
		float kept = pond(h, tints, honey)[0];
		h.assertTrue(kept > .5f && kept < 1, "the rest of the pond should keep the rest, not " + kept);

		for (int i = 0; i < 300; i++)
			tints.step(h.getLevel());
		float[] after = pond(h, tints, honey);
		h.assertTrue(Math.abs(after[0] - kept) < .005f, "the pond should keep all its colour, " + kept + " then "
			+ after[0]);
		h.assertTrue(after[1] > 0 && after[2] < after[1] * 1.1f, "it should be evenly coloured, from " + after[1]
			+ " to " + after[2]);
		for (int x = 3; x <= 9; x += 6)
			h.assertTrue(tints.amountAt(h.absolutePos(p(x, 2, 6))) == 0, "none should get into the glass");
		h.assertTrue(tints.amountAt(h.absolutePos(p(5, 4, 5))) == 0, "none should get into the air over it");

		WaterTints loaded = WaterTints.load(tints.save(new CompoundTag()));
		BlockPos corner = h.absolutePos(p(4, 3, 4));
		h.assertTrue(Math.abs(loaded.amountAt(corner, honey) - tints.amountAt(corner, honey)) < 1e-6f,
			"the colour should be kept with the world");
		h.succeed();
	}

	/** How much {@code liquid} the pond holds in all, and the least and most in any block of its water. */
	private static float[] pond(GameTestHelper h, WaterTints tints, FluidStack liquid) {
		float total = 0, least = Float.MAX_VALUE, most = 0;
		for (int x = 4; x <= 8; x++)
			for (int y = 2; y <= 3; y++)
				for (int z = 4; z <= 8; z++) {
					if (!h.getBlockState(p(x, y, z)).is(Blocks.WATER))
						continue;
					float in = tints.amountAt(h.absolutePos(p(x, y, z)), liquid);
					total += in;
					least = Math.min(least, in);
					most = Math.max(most, in);
				}
		return new float[] { total, least, most };
	}
}
