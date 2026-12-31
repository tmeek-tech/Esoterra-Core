package com.mcremix.ores;

import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DropExperienceBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/**
 * An ore with two looks (0.163.0; Taran, 2026-12-28: refine how the ores look "when exposed to the surface"): rich, as
 * ever, and {@link #LEAN}, a few of the same grains, or for coal its seam pinched thin. World generation lays the lean
 * one round the edges of a patch of ore that shows in the open air ({@link Body}), so the patch fades into its rock
 * rather than stopping at a block's side. It is the same ore, mined the same and as much of it; placed by hand it is
 * always rich.
 */
public class OreBlock extends Block {
	/** Whether only a little of the ore shows in the block. */
	public static final BooleanProperty LEAN = BooleanProperty.create("lean");

	public OreBlock(Properties properties) {
		super(properties);
		registerDefaultState(defaultBlockState().setValue(LEAN, false));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder.add(LEAN));
	}

	/** An ore's lean look, or the ore itself where it has none. */
	public static BlockState lean(BlockState ore) {
		return ore.hasProperty(LEAN) ? ore.setValue(LEAN, true) : ore;
	}

	/** One that gives experience when mined for its mineral. */
	public static class Gem extends DropExperienceBlock {
		public Gem(Properties properties, IntProvider xp) {
			super(properties, xp);
			registerDefaultState(defaultBlockState().setValue(LEAN, false));
		}

		@Override
		protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
			super.createBlockStateDefinition(builder.add(LEAN));
		}
	}

	/** One in a rock that is a pillar, basalt. */
	public static class Pillar extends RotatedPillarBlock {
		public Pillar(Properties properties) {
			super(properties);
			registerDefaultState(defaultBlockState().setValue(LEAN, false));
		}

		@Override
		protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
			super.createBlockStateDefinition(builder);
			builder.add(LEAN);
		}
	}
}
