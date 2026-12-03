package com.mcremix.gametest;

import static com.mcremix.gametest.GT.p;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.mcremix.McRemix;
import com.mcremix.village.RottedWood;
import com.mcremix.village.StructureRot;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkStatus;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.pieces.PiecesContainer;
import net.minecraft.world.level.levelgen.structure.structures.MineshaftPieces;
import net.minecraft.world.level.levelgen.structure.structures.MineshaftStructure;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Section 129 of BUILD_NOTES (0.92.0, Taran: "Use the rotted wood blocks for shipwrecks, in strongholds, and in abandoned
 * mineshafts"): as a shipwreck, mineshaft or stronghold is placed, a share of its wood rots ({@link StructureRot}).
 */
@GameTestHolder(McRemix.ID)
@PrefixGameTestTemplate(false)
public class StructureRotTests {
	/** Blocks set as world generation sets them: no neighbour told, so no water flows and no door half falls. */
	private static final int QUIET = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

	/**
	 * Shipwrecks rot the most, mineshafts a good part, strongholds some, by the structure tags; villages (which rot as
	 * ruins) and every other structure not at all.
	 */
	@GameTest(template = GT.PLATFORM)
	public static void structuresRotByTheirTags(GameTestHelper h) {
		Registry<Structure> structures = h.getLevel().registryAccess().registryOrThrow(Registries.STRUCTURE);
		Map<String, Float> shares = new LinkedHashMap<>();
		for (String wreck : List.of("shipwreck", "shipwreck_beached"))
			shares.put(wreck, StructureRot.MOST_SHARE);
		for (String mineshaft : List.of("mineshaft", "mineshaft_mesa"))
			shares.put(mineshaft, StructureRot.SOME_SHARE);
		shares.put("stronghold", StructureRot.LITTLE_SHARE);
		for (String other : List.of("village_plains", "village_taiga", "ancient_city", "desert_pyramid", "jungle_pyramid",
			"ocean_ruin_cold", "trail_ruins", "mansion", "pillager_outpost", "ruined_portal"))
			shares.put(other, 0f);
		List<String> wrong = new ArrayList<>();
		shares.forEach((id, share) -> {
			Holder<Structure> structure = structures.getHolderOrThrow(
				ResourceKey.create(Registries.STRUCTURE, new ResourceLocation("minecraft", id)));
			if (StructureRot.share(structure) != share)
				wrong.add(id + " rots " + StructureRot.share(structure) + ", not " + share);
		});
		h.assertTrue(wrong.isEmpty(), "each structure should rot its own share: " + wrong);
		h.assertTrue(StructureRot.MOST_SHARE > StructureRot.SOME_SHARE && StructureRot.SOME_SHARE > StructureRot.LITTLE_SHARE
			&& StructureRot.LITTLE_SHARE > 0, "shipwrecks should rot most, then mineshafts, then strongholds");
		h.succeed();
	}

	/**
	 * Each kind of wood a structure sets rots into its rotted kind as it stood: facing, half, hinge, open, its fence
	 * arms, and the water of one standing in water. A door rots whole, and nothing falls or flows.
	 */
	@GameTest(template = GT.PLATFORM)
	public static void woodRotsAsItStood(GameTestHelper h) {
		ServerLevel level = h.getLevel();
		Map<BlockPos, BlockState> sound = new LinkedHashMap<>();
		sound.put(p(1, 2, 1), Blocks.SPRUCE_LOG.defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.X));
		sound.put(p(2, 2, 1), Blocks.STRIPPED_SPRUCE_WOOD.defaultBlockState()
			.setValue(BlockStateProperties.AXIS, Direction.Axis.Z));
		sound.put(p(3, 2, 1), Blocks.SPRUCE_PLANKS.defaultBlockState());
		sound.put(p(4, 2, 1), Blocks.SPRUCE_STAIRS.defaultBlockState()
			.setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST).setValue(BlockStateProperties.HALF, Half.TOP)
			.setValue(BlockStateProperties.WATERLOGGED, true));
		sound.put(p(5, 2, 1), Blocks.SPRUCE_SLAB.defaultBlockState().setValue(BlockStateProperties.SLAB_TYPE, SlabType.TOP)
			.setValue(BlockStateProperties.WATERLOGGED, true));
		sound.put(p(6, 2, 1), Blocks.SPRUCE_FENCE.defaultBlockState().setValue(BlockStateProperties.NORTH, true)
			.setValue(BlockStateProperties.WATERLOGGED, true));
		sound.put(p(7, 2, 1), Blocks.SPRUCE_FENCE_GATE.defaultBlockState().setValue(BlockStateProperties.OPEN, true)
			.setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.WEST));
		sound.put(p(8, 2, 1), Blocks.SPRUCE_TRAPDOOR.defaultBlockState().setValue(BlockStateProperties.OPEN, true)
			.setValue(BlockStateProperties.HALF, Half.TOP).setValue(BlockStateProperties.WATERLOGGED, true));
		BlockState door = Blocks.SPRUCE_DOOR.defaultBlockState()
			.setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH)
			.setValue(BlockStateProperties.DOOR_HINGE, DoorHingeSide.RIGHT).setValue(BlockStateProperties.OPEN, true);
		sound.put(p(9, 2, 1), door);
		sound.put(p(9, 3, 1), door.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
		sound.forEach((pos, state) -> level.setBlock(h.absolutePos(pos), state, QUIET));
		// a share over one rots it all, whatever the patch
		StructureRot.rot(level, BoundingBox.fromCorners(h.absolutePos(p(1, 2, 1)), h.absolutePos(p(9, 3, 1))), 2);
		List<String> wrong = new ArrayList<>();
		sound.forEach((pos, state) -> {
			BlockState now = level.getBlockState(h.absolutePos(pos)), rotted = RottedWood.rotted(state);
			if (rotted == null || !now.equals(rotted))
				wrong.add(state + " became " + now + ", not " + rotted);
			else if (state.getOptionalValue(BlockStateProperties.WATERLOGGED).orElse(false) && !now.getFluidState().is(Fluids.WATER))
				wrong.add(now + " lost its water");
		});
		h.assertTrue(wrong.isEmpty(), "wood should rot as it stood: " + wrong);
		h.succeed();
	}

	/**
	 * A door rots whole as its lower half's place says, whichever half the rot reaches: a piece can end between them.
	 * Rotted are as many as the share would have.
	 */
	@GameTest(template = GT.PLATFORM)
	public static void aDoorRotsWholeWhicheverHalfComesFirst(GameTestHelper h) {
		ServerLevel level = h.getLevel();
		long seed = level.getSeed();
		float share = 0.5f;
		List<BlockPos> lowers = new ArrayList<>();
		for (int x = 1; x <= 14; x++)
			for (int z = 1; z <= 14; z += 3)
				lowers.add(h.absolutePos(p(x, 2, z)));
		BlockState door = Blocks.OAK_DOOR.defaultBlockState();
		for (BlockPos lower : lowers) {
			level.setBlock(lower, door, QUIET);
			level.setBlock(lower.above(), door.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER), QUIET);
		}
		for (int i = 0; i < lowers.size(); i++) {
			BlockPos half = i % 2 == 0 ? lowers.get(i).above() : lowers.get(i);
			StructureRot.rot(level, new BoundingBox(half), share);
		}
		List<String> wrong = new ArrayList<>();
		int rotted = 0;
		for (BlockPos lower : lowers) {
			BlockState below = level.getBlockState(lower), above = level.getBlockState(lower.above());
			boolean rots = StructureRot.rots(lower, false, share, seed);
			if (rots)
				rotted++;
			Block expected = rots ? RottedWood.rotted(door).getBlock() : Blocks.OAK_DOOR;
			if (!below.is(expected) || !above.is(expected) || below.getValue(DoorBlock.HALF) != DoubleBlockHalf.LOWER
				|| above.getValue(DoorBlock.HALF) != DoubleBlockHalf.UPPER)
				wrong.add(h.relativePos(lower) + ": " + below + " under " + above);
		}
		h.assertTrue(wrong.isEmpty(), "each door should rot whole, or not at all, as its lower half's place says: " + wrong);
		h.assertTrue(rotted > lowers.size() / 5 && rotted < lowers.size() * 4 / 5,
			"about half the doors should have rotted, " + rotted + " of " + lowers.size() + " did");
		h.succeed();
	}

	/**
	 * Over a wide stretch, each share of the wood rots, near enough; in the wet, more and never less, the same place
	 * that rots dry rotting wet.
	 */
	@GameTest(template = GT.PLATFORM)
	public static void theShareRotsAndMoreInTheWet(GameTestHelper h) {
		long seed = h.getLevel().getSeed();
		BlockPos origin = h.absolutePos(BlockPos.ZERO);
		List<String> wrong = new ArrayList<>();
		for (float share : new float[] { StructureRot.LITTLE_SHARE, StructureRot.SOME_SHARE, StructureRot.MOST_SHARE }) {
			int dry = 0, wet = 0, n = 0, drierWet = 0;
			for (int x = 0; x < 96; x++)
				for (int z = 0; z < 96; z++)
					for (int y = 0; y < 6; y++) {
						BlockPos pos = origin.offset(x, y, z);
						boolean d = StructureRot.rots(pos, false, share, seed), w = StructureRot.rots(pos, true, share, seed);
						n++;
						if (d)
							dry++;
						if (w)
							wet++;
						if (d && !w)
							drierWet++;
					}
			float dryShare = dry / (float) n, wetShare = wet / (float) n;
			if (Math.abs(dryShare - share) > 0.04f)
				wrong.add("dry wood rots " + dryShare + ", not about " + share);
			if (wetShare < Math.min(1, share * StructureRot.WET) - 0.06f)
				wrong.add("wet wood rots " + wetShare + ", not about " + share * StructureRot.WET);
			if (drierWet > 0)
				wrong.add(drierWet + " places rot dry but not wet at " + share);
		}
		h.assertTrue(wrong.isEmpty(), "rot should take its share: " + wrong);
		h.succeed();
	}

	/**
	 * A shipwreck placed far off, a chunk at a time as world generation places it (the last first), comes out with most
	 * of its wood rotted and some sound, each block as its own place says, so chunk order changes nothing.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 200)
	public static void aShipwreckRotsMostOfItsWood(GameTestHelper h) {
		ServerLevel level = h.getLevel();
		Registry<Structure> structures = level.registryAccess().registryOrThrow(Registries.STRUCTURE);
		Structure shipwreck = structures.getOrThrow(
			ResourceKey.create(Registries.STRUCTURE, new ResourceLocation("minecraft", "shipwreck")));
		ChunkGenerator generator = level.getChunkSource().getGenerator();
		ChunkPos at = new ChunkPos(h.absolutePos(BlockPos.ZERO).offset(-20000, 0, 20000));
		StructureStart start = shipwreck.generate(level.registryAccess(), generator, generator.getBiomeSource(),
			level.getChunkSource().randomState(), level.getStructureManager(), level.getSeed(), at, 0, level, b -> true);
		h.assertTrue(start.isValid(), "a shipwreck should generate far off");
		BoundingBox box = start.getBoundingBox();
		List<ChunkPos> chunks = new ArrayList<>(ChunkPos.rangeClosed(
			new ChunkPos(SectionPos.blockToSectionCoord(box.minX()), SectionPos.blockToSectionCoord(box.minZ())),
			new ChunkPos(SectionPos.blockToSectionCoord(box.maxX()), SectionPos.blockToSectionCoord(box.maxZ()))).toList());
		Collections.reverse(chunks);
		for (ChunkPos chunk : chunks) {
			List<ChunkAccess> around = new ArrayList<>();
			for (int dz = -2; dz <= 2; dz++)
				for (int dx = -2; dx <= 2; dx++)
					around.add(level.getChunk(chunk.x + dx, chunk.z + dz));
			WorldGenRegion region = new WorldGenRegion(level, around, ChunkStatus.FEATURES, 1);
			start.placeInChunk(region, level.structureManager().forWorldGenRegion(region), generator,
				RandomSource.create(chunk.toLong()), new BoundingBox(chunk.getMinBlockX(), level.getMinBuildHeight() + 1,
					chunk.getMinBlockZ(), chunk.getMaxBlockX(), level.getMaxBuildHeight() - 1, chunk.getMaxBlockZ()),
				chunk);
		}
		long seed = level.getSeed();
		Set<BlockPos> seen = new HashSet<>();
		List<String> wrong = new ArrayList<>();
		int rotted = 0, sound = 0;
		for (StructurePiece piece : start.getPieces())
			for (BlockPos pos : BlockPos.betweenClosed(piece.getBoundingBox().minX(), piece.getBoundingBox().minY(),
				piece.getBoundingBox().minZ(), piece.getBoundingBox().maxX(), piece.getBoundingBox().maxY(),
				piece.getBoundingBox().maxZ())) {
				if (!seen.add(pos.immutable()))
					continue;
				BlockState state = level.getBlockState(pos);
				boolean isRotted = RottedWood.is(state);
				if (!isRotted && RottedWood.rotted(state) == null)
					continue;
				boolean door = state.getBlock() instanceof DoorBlock;
				BlockPos key = door && state.getValue(DoorBlock.HALF) == DoubleBlockHalf.UPPER ? pos.below() : pos;
				boolean rots = StructureRot.rots(key, !door && !state.getFluidState().isEmpty(), StructureRot.MOST_SHARE,
					seed);
				if (isRotted)
					rotted++;
				else
					sound++;
				if (isRotted != rots && wrong.size() < 8)
					wrong.add(pos + " " + state);
			}
		McRemix.LOGGER.info("[gametest] shipwreck at {}: {} wood rotted, {} sound", at, rotted, sound);
		h.assertTrue(wrong.isEmpty(), "each block of the wreck should rot as its place says: " + wrong);
		float share = rotted / (float) Math.max(1, rotted + sound);
		h.assertTrue(rotted + sound > 40, "the wreck should be built of wood, found " + (rotted + sound));
		h.assertTrue(share > 0.5f && share < 0.9f && sound > 0,
			"most of a shipwreck's wood should rot, and some stay sound: " + rotted + " rotted, " + sound + " sound");
		h.succeed();
	}

	/**
	 * A mineshaft corridor crossing a cave lays its floor a block under its box and props it on log pillars down to the
	 * cave's floor, here as deep as they go: that wood rots as the corridor's own does, each block as its own place says,
	 * and the wood the pillars stand on, out of their reach, stays sound.
	 */
	@GameTest(template = GT.PLATFORM, timeoutTicks = 200)
	public static void aMineshaftRotsThePillarsUnderItsCorridors(GameTestHelper h) {
		ServerLevel level = h.getLevel();
		ChunkPos at = new ChunkPos(h.absolutePos(BlockPos.ZERO).offset(-24000, 0, 0));
		List<ChunkAccess> around = new ArrayList<>();
		for (int dz = -2; dz <= 2; dz++)
			for (int dx = -2; dx <= 2; dx++)
				around.add(level.getChunk(at.x + dx, at.z + dz));
		int x0 = at.getMinBlockX(), z0 = at.getMinBlockZ();
		// a cave floored in planks 22 under the corridor, rock under that, and a roof too high to hang a chain from
		for (int x = x0; x < x0 + 16; x++)
			for (int z = z0; z < z0 + 16; z++) {
				for (int y = -30; y < -22; y++)
					level.setBlock(new BlockPos(x, y, z), Blocks.STONE.defaultBlockState(), QUIET);
				level.setBlock(new BlockPos(x, -22, z), Blocks.OAK_PLANKS.defaultBlockState(), QUIET);
				level.setBlock(new BlockPos(x, 60, z), Blocks.STONE.defaultBlockState(), QUIET);
			}
		BoundingBox box = new BoundingBox(x0 + 6, 0, z0 + 2, x0 + 8, 2, z0 + 11);
		Structure mineshaft = level.registryAccess().registryOrThrow(Registries.STRUCTURE).getOrThrow(
			ResourceKey.create(Registries.STRUCTURE, new ResourceLocation("minecraft", "mineshaft")));
		StructureStart start = new StructureStart(mineshaft, at, 0, new PiecesContainer(List.of(
			new MineshaftPieces.MineShaftCorridor(0, RandomSource.create(91), box, Direction.SOUTH,
				MineshaftStructure.Type.NORMAL))));
		WorldGenRegion region = new WorldGenRegion(level, around, ChunkStatus.FEATURES, 1);
		start.placeInChunk(region, level.structureManager().forWorldGenRegion(region),
			level.getChunkSource().getGenerator(), RandomSource.create(at.toLong()), new BoundingBox(at.getMinBlockX(),
				level.getMinBuildHeight() + 1, at.getMinBlockZ(), at.getMaxBlockX(), level.getMaxBuildHeight() - 1,
				at.getMaxBlockZ()), at);
		long seed = level.getSeed();
		int under = 0, deep = 0, deepRotted = 0, floor = 0;
		List<String> wrong = new ArrayList<>();
		for (BlockPos pos : BlockPos.betweenClosed(box.minX(), -22, box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
			BlockState state = level.getBlockState(pos);
			boolean isRotted = RottedWood.is(state);
			if (!isRotted && RottedWood.rotted(state) == null)
				continue;
			boolean reached = pos.getY() >= box.minY() - StructureRot.below(start.getPieces().get(0));
			if (isRotted != (reached && StructureRot.rots(pos, !state.getFluidState().isEmpty(), StructureRot.SOME_SHARE,
				seed)) && wrong.size() < 8)
				wrong.add(pos.toShortString() + " " + state);
			if (!reached)
				floor++;
			else if (pos.getY() < box.minY()) {
				under++;
				if (pos.getY() < -10) {
					deep++;
					if (isRotted)
						deepRotted++;
				}
			}
		}
		McRemix.LOGGER.info("[gametest] mineshaft corridor at {}: {} wood under it, {} deep ({} rotted)", at, under, deep,
			deepRotted);
		h.assertTrue(wrong.isEmpty(), "each block under the corridor should rot as its place says: " + wrong);
		h.assertTrue(floor == 30, "the cave's plank floor, out of reach, should be there under the corridor: " + floor);
		h.assertTrue(under >= 30 + 4 * 20,
			"the corridor should floor the cave and prop it on four pillars 20 logs tall, found " + under + " wood");
		h.assertTrue(deepRotted > 0 && deepRotted < deep,
			"the pillars' deep logs should rot in part: " + deepRotted + " of " + deep);
		h.succeed();
	}
}
