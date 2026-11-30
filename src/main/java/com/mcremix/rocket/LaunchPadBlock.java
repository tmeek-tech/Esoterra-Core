package com.mcremix.rocket;

import com.mcremix.assembly.Blueprint;
import com.mcremix.registry.ModRocket;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/**
 * The launch pad (0.47.0): three blocks across and one tall, the floor a rocket stands on to leave Earth, formed from
 * steel casing round andesite bars since 0.70.0 ({@link RocketSection#PAD}). Pipes into any side fill the tanks of the
 * rocket on it, each fuel into its own tanks; a redstone signal into any part starts its count, as its crew would from
 * inside. Since 0.54.0 a flame trench runs under its grate, out to vents in the side it faces and the one opposite,
 * where the engine's smoke rolls out.
 */
public class LaunchPadBlock extends RocketSectionBlock<LaunchPadBlockEntity> {
	public static final BooleanProperty POWERED = BlockStateProperties.POWERED;

	public LaunchPadBlock(Properties properties) {
		super(properties, RocketSection.Kind.PAD);
	}

	@Override
	protected IntegerProperty partProperty() {
		return PART_9;
	}

	/** Built of steel casing round andesite bars, it forms when the last goes in (0.70.0). */
	@Override
	protected Blueprint blueprint() {
		return RocketSection.PAD;
	}

	/** Its flame trench runs the way it faces, out of vents in that side and the one opposite (0.54.0). */
	@Override
	protected boolean faces() {
		return true;
	}

	@Override
	protected BlockState defaults(BlockState state) {
		return state.setValue(POWERED, false);
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder.add(POWERED));
	}

	/** A signal coming on into any part asks the rocket standing on the pad to launch. */
	@Override
	@SuppressWarnings("deprecation")
	public void neighborChanged(BlockState state, Level level, BlockPos pos, Block from, BlockPos fromPos,
		boolean moving) {
		super.neighborChanged(state, level, pos, from, fromPos, moving);
		if (level.isClientSide)
			return;
		boolean powered = level.hasNeighborSignal(pos);
		if (powered == state.getValue(POWERED))
			return;
		level.setBlock(pos, state.setValue(POWERED, powered), Block.UPDATE_CLIENTS);
		if (!powered)
			return;
		RocketNoseBlockEntity nose = RocketStack.of(level, pos).noseEntity(level);
		if (nose != null)
			nose.requestLaunch(null);
	}

	@Override
	public Class<LaunchPadBlockEntity> getBlockEntityClass() {
		return LaunchPadBlockEntity.class;
	}

	@Override
	public BlockEntityType<? extends LaunchPadBlockEntity> getBlockEntityType() {
		return ModRocket.PAD_BE.get();
	}
}
