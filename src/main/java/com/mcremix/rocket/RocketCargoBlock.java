package com.mcremix.rocket;

import com.mcremix.registry.ModRocket;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * The cargo hold (0.47.0, Taran's card): a section between a rocket's tanks and its nose, holding as much as a double
 * chest. Whatever is in it counts toward the rocket's weight. Used, it opens; funnels and chutes reach it from any side.
 */
public class RocketCargoBlock extends RocketSectionBlock<RocketCargoBlockEntity> {
	public RocketCargoBlock(Properties properties) {
		super(properties, RocketSection.Kind.CARGO);
	}

	@Override
	protected IntegerProperty partProperty() {
		return PART_18;
	}

	@Override
	protected boolean faces() {
		return true;
	}

	@Override
	@SuppressWarnings("deprecation")
	public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
		BlockHitResult hit) {
		if (player.isShiftKeyDown())
			return InteractionResult.PASS;
		if (level.isClientSide)
			return InteractionResult.SUCCESS;
		RocketCargoBlockEntity hold = getBlockEntity(level, corePos(pos, state));
		if (hold == null)
			return InteractionResult.PASS;
		player.openMenu(new SimpleMenuProvider((id, inventory, p) -> ChestMenu.sixRows(id, inventory,
			hold.container(p)), Component.translatable("block.esoterra_core.rocket_cargo_hold")));
		return InteractionResult.SUCCESS;
	}

	/** What it holds spills out where it was, as a chest's does. */
	@Override
	protected void removed(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
		if (moving || newState.is(this) || level.isClientSide || !isCore(state))
			return;
		RocketCargoBlockEntity hold = getBlockEntity(level, pos);
		if (hold != null)
			hold.spill();
	}

	@Override
	public Class<RocketCargoBlockEntity> getBlockEntityClass() {
		return RocketCargoBlockEntity.class;
	}

	@Override
	public BlockEntityType<? extends RocketCargoBlockEntity> getBlockEntityType() {
		return ModRocket.CARGO_HOLD_BE.get();
	}
}
