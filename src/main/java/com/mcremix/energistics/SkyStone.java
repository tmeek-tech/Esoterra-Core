package com.mcremix.energistics;

import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;

import javax.annotation.Nullable;

import com.mcremix.McRemix;
import com.mcremix.moon.SkyStoneMeteorite;
import com.mcremix.moon.SkyStoneMeteorite.Part;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * What a sky stone meteorite ({@link SkyStoneMeteorite}) is built of: Applied Energistics' own blocks. Where its rock is
 * cut to half blocks it is that mod's sky stone slabs and stairs, whichever comes nearest to the corners asked for.
 */
@Mod.EventBusSubscriber(modid = McRemix.ID)
public final class SkyStone {
	private SkyStone() {}

	/** The block for a part of a meteorite, or null for none: too little of the rock to be worth a slab. */
	@Nullable
	public static BlockState state(SkyStoneMeteorite.Placed placed) {
		if (placed.part() == Part.ROCK)
			return Cut.NEAREST[placed.corners() & 0xFF];
		BlockState state = Kinds.STATES.get(placed.part());
		return placed.part().grows() ? state.setValue(BlockStateProperties.FACING,
			Direction.fromDelta(placed.dx(), placed.dy(), placed.dz())) : state;
	}

	private static final class Kinds {
		static final Map<Part, BlockState> STATES = new EnumMap<>(Part.class);
		static {
			STATES.put(Part.QUARTZ, Energistics.block("quartz_block").defaultBlockState());
			STATES.put(Part.DAMAGED, Energistics.block("damaged_budding_quartz").defaultBlockState());
			STATES.put(Part.CHIPPED, Energistics.block("chipped_budding_quartz").defaultBlockState());
			STATES.put(Part.FLAWED, Energistics.block("flawed_budding_quartz").defaultBlockState());
			STATES.put(Part.FLAWLESS, Energistics.block("flawless_budding_quartz").defaultBlockState());
			STATES.put(Part.SMALL_BUD, Energistics.block("small_quartz_bud").defaultBlockState());
			STATES.put(Part.MEDIUM_BUD, Energistics.block("medium_quartz_bud").defaultBlockState());
			STATES.put(Part.LARGE_BUD, Energistics.block("large_quartz_bud").defaultBlockState());
			STATES.put(Part.CLUSTER, Energistics.block("quartz_cluster").defaultBlockState());
			STATES.put(Part.CUBE, Energistics.block("mysterious_cube").defaultBlockState());
			STATES.put(Part.OPEN, Blocks.AIR.defaultBlockState());
		}
	}

	/** For each set of corners (a bit each, as in Meteorite.corners) the slab, stair or whole block nearest to it. */
	private static final class Cut {
		static final Block STAIRS = Energistics.block("sky_stone_stairs"), SLAB = Energistics.block("sky_stone_slab");
		static final BlockState[] NEAREST = new BlockState[256];
		static {
			Map<Integer, BlockState> cuts = new LinkedHashMap<>();
			cuts.put(0xFF, Energistics.block("sky_stone_block").defaultBlockState());
			for (Block block : new Block[] { SLAB, STAIRS })
				for (BlockState state : block.getStateDefinition().getPossibleStates())
					if (!state.getValue(BlockStateProperties.WATERLOGGED)
						&& !(block == SLAB && state.getValue(SlabBlock.TYPE) == SlabType.DOUBLE))
						cuts.putIfAbsent(corners(state), state);
			for (int wanted = 0; wanted < 256; wanted++) {
				int least = Integer.bitCount(wanted); // leaving it out altogether
				for (Map.Entry<Integer, BlockState> cut : cuts.entrySet()) {
					int off = Integer.bitCount(wanted ^ cut.getKey());
					if (off < least) {
						least = off;
						NEAREST[wanted] = cut.getValue();
					}
				}
			}
		}

		/** Which of its eight corners a block of this state fills. */
		static int corners(BlockState state) {
			VoxelShape shape = state.getShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
			int corners = 0;
			for (int i = 0; i < 8; i++) {
				double x = 0.25 + 0.5 * (i & 1), y = 0.25 + 0.5 * (i >> 2 & 1), z = 0.25 + 0.5 * (i >> 1 & 1);
				for (AABB box : shape.toAabbs())
					if (box.contains(x, y, z)) {
						corners |= 1 << i;
						break;
					}
			}
			return corners;
		}
	}

	/**
	 * Applied Energistics lets a tool better than iron through raw sky stone ten times as fast. Its slabs and stairs, which
	 * nothing in that mod leaves in the world, are as hard and had no such help.
	 */
	@SubscribeEvent
	public static void onBreakSpeed(PlayerEvent.BreakSpeed event) {
		if (!Energistics.there())
			return;
		BlockState state = event.getState();
		if ((state.is(Cut.STAIRS) || state.is(Cut.SLAB))
			&& event.getEntity().getMainHandItem().getDestroySpeed(state) > Tiers.IRON.getSpeed())
			event.setNewSpeed(event.getNewSpeed() * 10);
	}
}
