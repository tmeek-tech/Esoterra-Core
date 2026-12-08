package com.mcremix.gametest;

import com.mcremix.McRemix;
import com.mcremix.flint.FlintTools;
import com.mcremix.flint.LooseFlintBlock;
import com.mcremix.flint.LooseFlintFeature;
import com.mojang.brigadier.arguments.IntegerArgumentType;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Dev only, never in the jar: {@code /flintcount <chunks>} counts the loose flint (0.108.0) in the loaded chunks of the
 * square round the caller, by how far under the ground it lies, and the cave floors in the depths it is laid at, so how
 * common it is can be measured on a dev server (BUILD_NOTES section 146). The ground is found as the feature found it
 * (the top of solid ground, through trees), so the depths match {@link LooseFlintFeature}'s.
 */
@Mod.EventBusSubscriber(modid = McRemix.ID)
public class FlintCount {

	@SubscribeEvent
	public static void onCommands(RegisterCommandsEvent event) {
		event.getDispatcher().register(Commands.literal("flintcount").requires(s -> s.hasPermission(2))
			.then(Commands.argument("chunks", IntegerArgumentType.integer(0, 64))
				.executes(c -> count(c.getSource(), IntegerArgumentType.getInteger(c, "chunks")))));
	}

	private static int count(CommandSourceStack source, int radius) {
		ServerLevel level = source.getLevel();
		ChunkPos centre = new ChunkPos(BlockPos.containing(source.getPosition()));
		int chunks = 0, withFlint = 0, blocks = 0, pieces = 0, floors = 0, outside = 0, wet = 0;
		// on the ground (WWOO's pebbles, since 0.108.2), and stone buttons left
		int onGround = 0, buttons = 0;
		// pieces, and cave floors, 4-8, 9-16, 17-24 and 25-32 blocks under the ground
		int[] byDepth = new int[4], floorsByDepth = new int[4];
		// the nearest few lying dry 4 to 16 down, to go and look at
		java.util.TreeMap<Double, BlockPos> near = new java.util.TreeMap<>();
		for (int cx = centre.x - radius; cx <= centre.x + radius; cx++)
			for (int cz = centre.z - radius; cz <= centre.z + radius; cz++) {
				LevelChunk chunk = level.getChunkSource().getChunkNow(cx, cz);
				if (chunk == null)
					continue;
				chunks++;
				int[] grounds = new int[256];
				for (int x = 0; x < 16; x++)
					for (int z = 0; z < 16; z++) {
						int ground = ground(chunk, x, z);
						grounds[x * 16 + z] = ground;
						for (int depth = LooseFlintFeature.SHALLOWEST; depth <= LooseFlintFeature.DEEPEST; depth++) {
							BlockPos pos = chunk.getPos().getBlockAt(x, ground - depth, z);
							BlockState state = chunk.getBlockState(pos);
							if (state.is(FlintTools.LOOSE_FLINT.get()) || LooseFlintFeature.liesOn(level, pos)) {
								floors++;
								floorsByDepth[bin(depth)]++;
							}
						}
					}
				boolean any = false;
				LevelChunkSection[] sections = chunk.getSections();
				for (int i = 0; i < sections.length; i++) {
					LevelChunkSection section = sections[i];
					if (section.hasOnlyAir()
						|| !section.maybeHas(s -> s.is(FlintTools.LOOSE_FLINT.get()) || s.is(Blocks.STONE_BUTTON)))
						continue;
					int baseY = chunk.getSectionYFromSectionIndex(i) * 16;
					for (int x = 0; x < 16; x++)
						for (int y = 0; y < 16; y++)
							for (int z = 0; z < 16; z++) {
								BlockState state = section.getBlockState(x, y, z);
								if (state.is(Blocks.STONE_BUTTON))
									buttons++;
								if (!state.is(FlintTools.LOOSE_FLINT.get()))
									continue;
								any = true;
								blocks++;
								int n = state.getValue(LooseFlintBlock.PIECES);
								pieces += n;
								if (state.getValue(LooseFlintBlock.WATERLOGGED))
									wet += n;
								int depth = grounds[x * 16 + z] - (baseY + y);
								if (depth <= 0)
									onGround += n;
								if (depth < LooseFlintFeature.SHALLOWEST || depth > LooseFlintFeature.DEEPEST)
									outside += n;
								else
									byDepth[bin(depth)] += n;
								if (depth <= 16 && !state.getValue(LooseFlintBlock.WATERLOGGED)) {
									BlockPos at = chunk.getPos().getBlockAt(x, baseY + y, z);
									near.put(at.distToCenterSqr(source.getPosition()) + near.size() * 1e-6, at);
								}
							}
				}
				if (any)
					withFlint++;
			}
		StringBuilder bins = new StringBuilder();
		String[] names = { "4-8", "9-16", "17-24", "25-32" };
		for (int i = 0; i < 4; i++)
			bins.append(String.format("; %s down: %d pieces on %d floors (%.1f per 100)", names[i], byDepth[i],
				floorsByDepth[i], floorsByDepth[i] == 0 ? 0 : 100.0 * byDepth[i] / floorsByDepth[i]));
		String counts = String.format("flintcount: %d chunks, %d with flint; %d blocks, %d pieces (%.2f a chunk), "
			+ "%d of them under water, %d outside 4-32; %.2f pieces per 100 cave floors%s", chunks, withFlint, blocks,
			pieces, chunks == 0 ? 0 : (double) pieces / chunks, wet, outside, floors == 0 ? 0 : 100.0 * pieces / floors,
			bins);
		StringBuilder where = new StringBuilder("; nearest dry 4-16 down:");
		near.values().stream().limit(8).forEach(p -> where.append(' ').append(p.toShortString().replace(", ", ",")));
		String report = counts + String.format("; %d pieces on the ground, %d stone buttons", onGround, buttons) + where;
		McRemix.LOGGER.info(report);
		source.sendSuccess(() -> Component.literal(report), false);
		return pieces;
	}

	private static int bin(int depth) {
		return depth <= 8 ? 0 : Math.min(3, (depth - 1) / 8);
	}

	/** The first open block over solid ground in a column, through trees, as the placed feature's heightmap saw it. */
	private static int ground(LevelChunk chunk, int x, int z) {
		int y = chunk.getHeight(Heightmap.Types.OCEAN_FLOOR, x, z);
		BlockPos.MutableBlockPos pos = chunk.getPos().getBlockAt(x, y, z).mutable();
		while (pos.getY() > chunk.getMinBuildHeight()) {
			BlockState state = chunk.getBlockState(pos);
			if (!state.is(BlockTags.LOGS) && !state.is(BlockTags.LEAVES) && state.blocksMotion())
				break;
			pos.move(0, -1, 0);
		}
		return pos.getY() + 1;
	}
}
