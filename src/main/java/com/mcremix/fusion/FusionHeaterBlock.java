package com.mcremix.fusion;

import com.mcremix.registry.ModMoon;
import com.simibubi.create.api.boiler.BoilerHeater;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.foundation.block.IBE;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/**
 * The fusion heater (0.54.0, Taran's card: helium-3 as "fuel for a fusion heater"): helium-3 from the moon's dust,
 * burnt in a magnetic bottle under one of Create's boilers. Set under a boiler with an engine or whistle to drive, it
 * burns a mB of helium-3 a second and boils it as two superheated blaze burners would ({@link FusionHeaterBlockEntity}).
 */
public class FusionHeaterBlock extends Block implements IBE<FusionHeaterBlockEntity>, IWrenchable {
	public static final BooleanProperty LIT = BlockStateProperties.LIT;

	public FusionHeaterBlock(Properties properties) {
		super(properties);
		registerDefaultState(defaultBlockState().setValue(LIT, false));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder.add(LIT));
	}

	public static int lightLevel(BlockState state) {
		return state.getValue(LIT) ? 10 : 0;
	}

	/** Create's boilers read its heat through this: all of it while it burns, none while it waits. */
	public static float boilerHeat(Level level, BlockPos pos, BlockState state) {
		return state.getValue(LIT) ? FusionHeaterBlockEntity.HEAT : BoilerHeater.NO_HEAT;
	}

	@Override
	@SuppressWarnings("deprecation")
	public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
		IBE.onRemove(state, level, pos, newState);
	}

	@Override
	public Class<FusionHeaterBlockEntity> getBlockEntityClass() {
		return FusionHeaterBlockEntity.class;
	}

	@Override
	public BlockEntityType<? extends FusionHeaterBlockEntity> getBlockEntityType() {
		return ModMoon.FUSION_HEATER_BE.get();
	}
}
