package com.mcremix.rocket;

import com.mcremix.registry.ModRocket;

import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/**
 * The engine section (0.47.0): the rocket's bottom, three blocks across and two tall. One big engine, a titanium
 * chamber and turbopump over a steel bell, inside a body standing on four fins that are its legs, so it lands where
 * there is no pad. It burns while {@link #LIT}, Blazing hot: the nose lights it three seconds before lift-off, and it
 * goes out when the rocket lands.
 */
public class RocketEngineBlock extends RocketSectionBlock<RocketPartBlockEntity> {
	public static final BooleanProperty LIT = BlockStateProperties.LIT;

	public RocketEngineBlock(Properties properties) {
		super(properties, RocketSection.Kind.ENGINE);
	}

	@Override
	protected IntegerProperty partProperty() {
		return PART_18;
	}

	@Override
	protected BlockState defaults(BlockState state) {
		return state.setValue(LIT, false);
	}

	@Override
	protected void createBlockStateDefinition(
		net.minecraft.world.level.block.state.StateDefinition.Builder<net.minecraft.world.level.block.Block, BlockState> builder) {
		super.createBlockStateDefinition(builder.add(LIT));
	}

	public static boolean isEngine(BlockState state) {
		return state.getBlock() instanceof RocketEngineBlock;
	}

	public static boolean isLit(BlockState state) {
		return isEngine(state) && state.getValue(LIT);
	}

	/**
	 * How bright a part is: the core, where the bell is, glows while it burns. Asked of every state as the block is
	 * made, before it knows its kind, so it goes by the engine's.
	 */
	public static int light(BlockState state) {
		return isLit(state) && state.getValue(PART_18) == RocketSection.Kind.ENGINE.core() ? 15 : 0;
	}

	@Override
	public Class<RocketPartBlockEntity> getBlockEntityClass() {
		return RocketPartBlockEntity.class;
	}

	@Override
	public BlockEntityType<? extends RocketPartBlockEntity> getBlockEntityType() {
		return ModRocket.ENGINE_BE.get();
	}
}
