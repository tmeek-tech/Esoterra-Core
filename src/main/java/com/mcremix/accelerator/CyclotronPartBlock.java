package com.mcremix.accelerator;

import com.mcremix.assembly.Blueprint;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/**
 * Every block of a cyclotron's magnet but its heart (0.135.0): its share of the yoke, the coils and the dee chamber,
 * handing on whatever is asked of it to the heart, {@link CyclotronBlockEntity}.
 */
public class CyclotronPartBlock extends FormedPartBlock {
	public static final IntegerProperty PART = IntegerProperty.create("part", 0, CyclotronLayout.PARTS - 1);
	public static final BooleanProperty SUPERCONDUCTING = CyclotronBlock.SUPERCONDUCTING;

	public CyclotronPartBlock(Properties properties) {
		super(properties);
		registerDefaultState(defaultBlockState().setValue(SUPERCONDUCTING, false));
	}

	@Override
	protected IntegerProperty partProperty() {
		return PART;
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder.add(SUPERCONDUCTING));
	}

	@Override
	public Footprint footprint() {
		return CyclotronLayout.MAGNET;
	}

	@Override
	public int heart() {
		return CyclotronLayout.HEART;
	}

	@Override
	public Blueprint blueprint(BlockState state) {
		return CyclotronLayout.blueprint(state);
	}
}
